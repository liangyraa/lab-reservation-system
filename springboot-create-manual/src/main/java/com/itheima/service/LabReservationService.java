package com.itheima.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.dto.ReservationDTO;
import com.itheima.entity.*;
import com.itheima.mapper.LabReservationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class LabReservationService extends ServiceImpl<LabReservationMapper, LabReservation> {

    /** 预约状态常量，避免业务代码里散落字符串字面量 */
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_REJECTED = "REJECTED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    @Autowired
    @Lazy
    private LabService labService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private AdminService adminService;

    public List<LabReservation> findByStatus(String status) {
        return baseMapper.selectListByStatus(status);
    }

    /**
     * 提交预约。
     *
     * <p>提交阶段做"能否约"的前置校验：已被批准的时段直接拒绝，同一申请人重复约同一时段也拒绝。
     * 注意：这里只做前置过滤（提升用户体验），真正决定时段归属的是审批环节的串行化校验，
     * 因为提交时可能存在多条 PENDING，最终只有一条能被批准。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean submitReservation(Long userId, String userName, ReservationDTO dto, Integer userType) {
        Lab lab = labService.getById(dto.getLabId());
        if (lab == null) {
            throw new IllegalStateException("实验室不存在");
        }
        if (lab.getStatus() != null && lab.getStatus() != 1) {
            throw new IllegalStateException("该实验室已被禁用，无法预约");
        }
        validateTimeRange(dto);

        LocalTime start = dto.getStartTime().toLocalTime();
        LocalTime end = dto.getEndTime().toLocalTime();

        if (!checkLabAvailable(dto.getLabId(), dto.getReservationDate(), start, end, null)) {
            throw new IllegalStateException("该时间段已被预约，请选择其他时间段");
        }
        if (hasOverlappingReservationOfApplicant(userId, userType, dto.getReservationDate(), start, end)) {
            throw new IllegalStateException("你在该时间段已有预约，请勿重复提交");
        }

        LabReservation reservation = new LabReservation();
        reservation.setLabId(dto.getLabId());
        reservation.setUserId(userId);
        reservation.setUserName(userName);
        reservation.setUserType(userType);
        reservation.setReservationDate(dto.getReservationDate());
        reservation.setStartTime(dto.getStartTime());
        reservation.setEndTime(dto.getEndTime());
        reservation.setPurpose(dto.getPurpose());
        reservation.setStatus(STATUS_PENDING);
        reservation.setCreateTime(LocalDateTime.now());
        reservation.setUpdateTime(LocalDateTime.now());
        return this.save(reservation);
    }

    /** 时间合法性校验：开始早于结束、日期不在过去 */
    private void validateTimeRange(ReservationDTO dto) {
        if (dto.getReservationDate() == null || dto.getStartTime() == null || dto.getEndTime() == null) {
            throw new IllegalArgumentException("预约日期和时段不能为空");
        }
        if (!dto.getStartTime().isBefore(dto.getEndTime())) {
            throw new IllegalArgumentException("开始时间必须早于结束时间");
        }
        if (dto.getReservationDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("不能预约过去的日期");
        }
    }

    public List<LabReservation> findReservationsByApplicant(Long userId, Integer userType) {
        return baseMapper.selectByUserIdWithLabName(userId, userType);
    }

    /**
     * 审批预约（通过 / 驳回）。
     *
     * <p>并发正确性由三层保证：</p>
     * <ol>
     *   <li><b>事务</b>：整个"校验 + 改状态"在同一事务内，中途异常整体回滚；</li>
     *   <li><b>悲观锁</b>：先对实验室行执行 {@code SELECT ... FOR UPDATE}，
     *       把"同一实验室的审批"串行化，杜绝两个管理员同时批准两条重叠申请（双批）；</li>
     *   <li><b>条件更新（CAS）</b>：{@code WHERE id = ? AND status = 'PENDING'}，
     *       重复点击/重复请求只会成功一次，保证接口幂等。</li>
     * </ol>
     *
     * <p>隔离级别取 READ_COMMITTED：悲观锁只保证互斥，校验语句还必须能读到
     * 前一个事务刚提交的 APPROVED 记录，否则仍会基于过期快照放行。</p>
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public boolean reviewReservation(Long reservationId, Long approverId, Integer status, String rejectReason) {
        if (reservationId == null) {
            throw new IllegalArgumentException("预约ID不能为空");
        }
        if (status == null || (status != 1 && status != 0)) {
            throw new IllegalArgumentException("审批结果不合法");
        }

        LabReservation reservation = this.getById(reservationId);
        if (reservation == null) {
            return false;
        }
        if (!STATUS_PENDING.equals(reservation.getStatus())) {
            // 已被处理（通过/驳回/取消），不重复审批
            return false;
        }

        // 串行化同一实验室的审批请求
        if (!labService.lockById(reservation.getLabId())) {
            throw new IllegalStateException("实验室不存在");
        }

        if (status == 1 && !checkLabAvailable(
                reservation.getLabId(),
                reservation.getReservationDate(),
                reservation.getStartTime().toLocalTime(),
                reservation.getEndTime().toLocalTime(),
                reservationId)) {
            throw new IllegalStateException("该时间段已有其他预约被批准，无法通过此申请");
        }

        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateWrapper<LabReservation> update = new LambdaUpdateWrapper<>();
        update.eq(LabReservation::getId, reservationId)
                .eq(LabReservation::getStatus, STATUS_PENDING)
                .set(LabReservation::getStatus, status == 1 ? STATUS_APPROVED : STATUS_REJECTED)
                .set(LabReservation::getApproverId, approverId)
                .set(LabReservation::getApprovalTime, now)
                .set(LabReservation::getUpdateTime, now);

        if (status != 1) {
            update.set(LabReservation::getRejectReason, rejectReason == null ? "" : rejectReason);
        }

        return this.update(null, update);
    }

    public LabReservation getReservationById(Long id) {
        return this.getById(id);
    }

    /**
     * 取消预约（仅限本人的待审批预约）。
     *
     * <p>为什么要有这个方法：原实现把「判断状态 → 改状态」写在 Controller 里，
     * 既没有事务也没有条件更新，学生点取消与管理员点通过同时发生时，
     * 两条 UPDATE 互相覆盖，可能出现「已取消的预约被改成已通过」。</p>
     *
     * <p>这里统一收进 Service 并改为条件更新：
     * {@code WHERE id=? AND status='PENDING'}，与审批路径争抢同一条记录时，
     * 只有先到的那个能改动，后到的影响 0 行、返回 false，不会覆盖对方的结果。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelReservation(Long reservationId, Long userId) {
        LabReservation reservation = this.getById(reservationId);
        if (reservation == null) {
            throw new IllegalStateException("预约记录不存在");
        }
        if (userId == null || !userId.equals(reservation.getUserId())) {
            throw new IllegalStateException("无权操作此预约");
        }
        if (!STATUS_PENDING.equals(reservation.getStatus())) {
            throw new IllegalStateException("只能取消待审批的预约");
        }

        // 与审批路径保持同一加锁顺序：先锁实验室行，再改预约行。
        // 否则审批持 lab 锁等预约行、取消持预约行等 lab 锁，会形成循环等待 → 死锁。
        labService.lockById(reservation.getLabId());

        LambdaUpdateWrapper<LabReservation> update = new LambdaUpdateWrapper<>();
        update.eq(LabReservation::getId, reservationId)
                .eq(LabReservation::getStatus, STATUS_PENDING)
                .set(LabReservation::getStatus, STATUS_CANCELLED)
                .set(LabReservation::getUpdateTime, LocalDateTime.now());
        return this.update(null, update);
    }

    /**
     * 判断某实验室在指定日期的指定时段是否可预约。
     *
     * <p>数据库层的区间重叠判定：{@code 已有开始 < 本次结束 AND 已有结束 > 本次开始}，
     * 两个左闭右开区间相交即为冲突，因此 10:00-12:00 与 12:00-14:00 不算冲突。</p>
     */
    public boolean checkLabAvailable(Long labId, LocalDate reservationDate, LocalTime startTime, LocalTime endTime, Long excludeId) {
        LocalDateTime start = LocalDateTime.of(reservationDate, startTime);
        LocalDateTime end = LocalDateTime.of(reservationDate, endTime);

        LambdaQueryWrapper<LabReservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReservation::getLabId, labId)
                .eq(LabReservation::getReservationDate, reservationDate)
                .eq(LabReservation::getStatus, STATUS_APPROVED)
                .lt(LabReservation::getStartTime, end)
                .gt(LabReservation::getEndTime, start);

        if (excludeId != null) {
            wrapper.ne(LabReservation::getId, excludeId);
        }
        return this.count(wrapper) == 0;
    }

    /** 同一申请人在同一时段是否已有待审批/已通过的预约（防重复提交） */
    public boolean hasOverlappingReservationOfApplicant(Long userId, Integer userType, LocalDate reservationDate,
                                                        LocalTime startTime, LocalTime endTime) {
        if (userId == null) {
            return false;
        }
        LocalDateTime start = LocalDateTime.of(reservationDate, startTime);
        LocalDateTime end = LocalDateTime.of(reservationDate, endTime);

        LambdaQueryWrapper<LabReservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReservation::getUserId, userId)
                .eq(LabReservation::getUserType, userType)
                .eq(LabReservation::getReservationDate, reservationDate)
                .in(LabReservation::getStatus, STATUS_PENDING, STATUS_APPROVED)
                .lt(LabReservation::getStartTime, end)
                .gt(LabReservation::getEndTime, start);
        return this.count(wrapper) > 0;
    }

    public List<LabReservation> getReservationsByTab(String tab) {
        LambdaQueryWrapper<LabReservation> wrapper = new LambdaQueryWrapper<>();

        if ("pending".equals(tab)) {
            wrapper.eq(LabReservation::getStatus, STATUS_PENDING);
        } else if ("approved".equals(tab)) {
            wrapper.eq(LabReservation::getStatus, STATUS_APPROVED);
        } else if ("rejected".equals(tab)) {
            wrapper.eq(LabReservation::getStatus, STATUS_REJECTED);
        }

        wrapper.orderByDesc(LabReservation::getCreateTime);
        return this.list(wrapper);
    }

    /**
     * 批量回填实验室名、申请人姓名、审批人姓名。
     *
     * <p>原实现是在循环里逐条 {@code getById}，一页 50 条会产生 100 多次数据库往返（N+1）；
     * 这里改为：先收集所有 ID，按维度各发一次 {@code IN} 查询，再在内存里映射，
     * 无论多少条记录，固定 4 次查询。</p>
     */
    public void fillLabAndUserInfo(List<LabReservation> list) {
        if (list == null || list.isEmpty()) {
            return;
        }

        Set<Long> labIds = new HashSet<>();
        Set<Long> studentIds = new HashSet<>();
        Set<Long> teacherIds = new HashSet<>();
        Set<Long> adminIds = new HashSet<>();
        Set<Long> approverIds = new HashSet<>();

        for (LabReservation r : list) {
            if (r.getLabId() != null) {
                labIds.add(r.getLabId());
            }
            if (r.getUserId() != null && r.getUserType() != null) {
                if (r.getUserType() == 1) {
                    studentIds.add(r.getUserId());
                } else if (r.getUserType() == 2) {
                    teacherIds.add(r.getUserId());
                } else if (r.getUserType() == 0) {
                    adminIds.add(r.getUserId());
                }
            }
            if (r.getApproverId() != null) {
                approverIds.add(r.getApproverId());
            }
        }

        Map<Long, String> labNameMap = new HashMap<>();
        if (!labIds.isEmpty()) {
            for (Lab lab : labService.listByIds(labIds)) {
                labNameMap.put(lab.getId(), lab.getLabName());
            }
        }

        Map<Long, String> studentNameMap = new HashMap<>();
        if (!studentIds.isEmpty()) {
            for (Student s : studentService.listByIds(studentIds)) {
                studentNameMap.put(s.getId(), s.getName());
            }
        }

        Map<Long, String> teacherNameMap = new HashMap<>();
        if (!teacherIds.isEmpty()) {
            for (Teacher t : teacherService.listByIds(teacherIds)) {
                teacherNameMap.put(t.getId(), t.getName());
            }
        }

        Map<Long, String> adminNameMap = new HashMap<>();
        Set<Long> allAdminIds = new HashSet<>(adminIds);
        allAdminIds.addAll(approverIds);
        if (!allAdminIds.isEmpty()) {
            for (Admin a : adminService.listByIds(allAdminIds)) {
                adminNameMap.put(a.getId(), a.getName());
            }
        }

        for (LabReservation r : list) {
            if (r.getLabId() != null) {
                r.setLabName(labNameMap.get(r.getLabId()));
            }
            if (r.getUserId() != null && r.getUserType() != null) {
                String name = null;
                if (r.getUserType() == 1) {
                    name = studentNameMap.get(r.getUserId());
                } else if (r.getUserType() == 2) {
                    name = teacherNameMap.get(r.getUserId());
                } else if (r.getUserType() == 0) {
                    name = adminNameMap.get(r.getUserId());
                }
                if (name != null) {
                    r.setUserName(name);
                }
            }
            if (r.getApproverId() != null) {
                r.setApproverName(adminNameMap.get(r.getApproverId()));
            }
        }
    }

    public List<LabReservation> getReservationsForExport(LocalDate startDate, LocalDate endDate, String userName) {
        LambdaQueryWrapper<LabReservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReservation::getStatus, STATUS_APPROVED);

        if (startDate != null && endDate != null) {
            wrapper.between(LabReservation::getReservationDate, startDate, endDate);
        } else if (startDate != null) {
            wrapper.ge(LabReservation::getReservationDate, startDate);
        } else if (endDate != null) {
            wrapper.le(LabReservation::getReservationDate, endDate);
        }

        wrapper.orderByDesc(LabReservation::getCreateTime);
        List<LabReservation> list = this.list(wrapper);

        // 批量回填后再在内存里按姓名过滤，避免逐条查库
        fillLabAndUserInfo(list);

        if (userName != null && !userName.isEmpty()) {
            list = list.stream()
                    .filter(r -> r.getUserName() != null && r.getUserName().contains(userName))
                    .collect(Collectors.toList());
        }

        return list;
    }
}
