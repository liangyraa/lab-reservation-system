package com.itheima.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.entity.Lab;
import com.itheima.entity.LabReservation;
import com.itheima.mapper.LabMapper;
import com.itheima.mapper.LabReservationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class LabService extends ServiceImpl<LabMapper, Lab> {

    @Autowired
    private LabReservationService labReservationService;

    @Autowired
    private LabReservationMapper reservationMapper;

    public Page<Lab> getLabPage(Integer pageNum, Integer pageSize, String keyword) {
        Page<Lab> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Lab> wrapper = new LambdaQueryWrapper<>();

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(Lab::getLabName, keyword)
                    .or()
                    .like(Lab::getLocation, keyword));
        }

        wrapper.orderByAsc(Lab::getId);
        Page<Lab> result = this.page(page, wrapper);

        LocalDate today = LocalDate.now();

        String[][] slots = {
                {"08:00-10:00", "08:00:00", "10:00:00"},
                {"10:00-12:00", "10:00:00", "12:00:00"},
                {"14:00-16:00", "14:00:00", "16:00:00"},
                {"16:00-18:00", "16:00:00", "18:00:00"},
                {"19:00-21:00", "19:00:00", "21:00:00"}
        };

        for (Lab lab : result.getRecords()) {
            LambdaQueryWrapper<LabReservation> resWrapper = new LambdaQueryWrapper<>();
            resWrapper.eq(LabReservation::getLabId, lab.getId())
                    .eq(LabReservation::getReservationDate, today)
                    .in(LabReservation::getStatus, "PENDING", "APPROVED");

            List<LabReservation> reservations = labReservationService.list(resWrapper);

            List<Map<String, Object>> timeSlots = new ArrayList<>();
            boolean hasApproved = false;
            boolean hasPending = false;

            for (String[] slot : slots) {
                Map<String, Object> slotInfo = new HashMap<>();
                slotInfo.put("timeSlot", slot[0]);

                boolean isBooked = false;
                LocalTime slotStart = LocalTime.parse(slot[1]);
                LocalTime slotEnd = LocalTime.parse(slot[2]);

                for (LabReservation res : reservations) {
                    if (res.getStartTime() == null || res.getEndTime() == null) {
                        continue;
                    }

                    LocalTime resStart = res.getStartTime().toLocalTime();
                    LocalTime resEnd = res.getEndTime().toLocalTime();

                    if (resStart.isBefore(slotEnd) && resEnd.isAfter(slotStart)) {
                        isBooked = true;
                        if ("APPROVED".equals(res.getStatus())) hasApproved = true;
                        if ("PENDING".equals(res.getStatus())) hasPending = true;
                        break;
                    }
                }

                slotInfo.put("booked", isBooked);
                timeSlots.add(slotInfo);
            }

            lab.setTimeSlots(timeSlots);

            if (hasApproved) {
                lab.setUseStatus("使用中");
            } else if (hasPending) {
                lab.setUseStatus("待审批");
            } else {
                lab.setUseStatus("空闲");
            }
        }

        return result;
    }

    public List<Lab> getAllLabs() {
        LambdaQueryWrapper<Lab> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Lab::getStatus, 1);
        return this.list(wrapper);
    }

    /**
     * 对实验室行加悲观写锁：{@code SELECT ... FOR UPDATE}。
     *
     * <p>以"实验室"为粒度把并发的审批请求串行化——同一实验室同时只有一个事务能进入
     * "查冲突 + 改状态"的临界区，从而避免两个管理员同时批准同一时段的两条申请（双批）。
     * 锁在调用方事务提交或回滚时自动释放，因此<b>必须在事务内调用</b>。</p>
     *
     * @return 实验室是否存在
     */
    public boolean lockById(Long labId) {
        if (labId == null) {
            return false;
        }
        LambdaQueryWrapper<Lab> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Lab::getId, labId).last("FOR UPDATE");
        return !this.list(wrapper).isEmpty();
    }

    public Lab getLabWithTimeSlots(Long labId) {
        Lab lab = this.getById(labId);
        if (lab == null) {
            return null;
        }

        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime todayEnd = LocalDateTime.now().toLocalDate().atTime(23, 59, 59);

        LambdaQueryWrapper<LabReservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReservation::getLabId, labId)
                .ge(LabReservation::getStartTime, todayStart)
                .le(LabReservation::getEndTime, todayEnd)
                .in(LabReservation::getStatus, "PENDING", "APPROVED");

        List<LabReservation> reservations = labReservationService.list(wrapper);

        List<Map<String, Object>> timeSlots = new ArrayList<>();
        String[][] slots = {
                {"08:00-10:00", "08:00:00", "10:00:00"},
                {"10:00-12:00", "10:00:00", "12:00:00"},
                {"14:00-16:00", "14:00:00", "16:00:00"},
                {"16:00-18:00", "16:00:00", "18:00:00"},
                {"19:00-21:00", "19:00:00", "21:00:00"}
        };

        for (String[] slot : slots) {
            Map<String, Object> slotInfo = new HashMap<>();
            slotInfo.put("timeSlot", slot[0]);
            slotInfo.put("startTime", slot[1]);
            slotInfo.put("endTime", slot[2]);

            boolean isBooked = false;
            boolean isPending = false;
            String bookedBy = "";
            String purpose = "";
            String status = "";

            LocalTime slotStart = LocalTime.parse(slot[1]);
            LocalTime slotEnd = LocalTime.parse(slot[2]);

            for (LabReservation reservation : reservations) {
                LocalTime resStart = reservation.getStartTime().toLocalTime();
                LocalTime resEnd = reservation.getEndTime().toLocalTime();

                if (resStart.isBefore(slotEnd) && resEnd.isAfter(slotStart)) {
                    if ("APPROVED".equals(reservation.getStatus())) {
                        isBooked = true;
                    } else if ("PENDING".equals(reservation.getStatus())) {
                        isPending = true;
                    }
                    bookedBy = reservation.getUserName() != null ? reservation.getUserName() : "未知";
                    purpose = reservation.getPurpose();
                    status = reservation.getStatus();
                }
            }

            slotInfo.put("booked", isBooked);
            slotInfo.put("pending", isPending);
            slotInfo.put("bookedBy", bookedBy);
            slotInfo.put("purpose", purpose);
            slotInfo.put("status", status);
            timeSlots.add(slotInfo);
        }

        lab.setTimeSlots(timeSlots);
        return lab;
    }

    public Lab getLabWithTimeSlots(Long labId, String dateStr) {
        Lab lab = this.getById(labId);
        if (lab == null) {
            return null;
        }

        LocalDate queryDate = (dateStr != null && !dateStr.isEmpty())
                ? LocalDate.parse(dateStr)
                : LocalDate.now();

        LambdaQueryWrapper<LabReservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReservation::getLabId, labId)
                .eq(LabReservation::getReservationDate, queryDate)
                .ne(LabReservation::getStatus, "CANCELLED");

        List<LabReservation> reservations = labReservationService.list(wrapper);

        List<Map<String, Object>> timeSlots = new ArrayList<>();
        String[][] slots = {
                {"08:00-10:00", "08:00:00", "10:00:00"},
                {"10:00-12:00", "10:00:00", "12:00:00"},
                {"14:00-16:00", "14:00:00", "16:00:00"},
                {"16:00-18:00", "16:00:00", "18:00:00"},
                {"19:00-21:00", "19:00:00", "21:00:00"}
        };

        for (String[] slot : slots) {
            Map<String, Object> slotInfo = new HashMap<>();
            slotInfo.put("timeSlot", slot[0]);
            slotInfo.put("startTime", slot[1]);
            slotInfo.put("endTime", slot[2]);

            boolean isBooked = false;
            boolean isPending = false;
            String bookedBy = "";
            String purpose = "";
            String status = "";

            LocalTime slotStart = LocalTime.parse(slot[1]);
            LocalTime slotEnd = LocalTime.parse(slot[2]);

            for (LabReservation reservation : reservations) {
                LocalTime resStart = reservation.getStartTime().toLocalTime();
                LocalTime resEnd = reservation.getEndTime().toLocalTime();

                if (resStart.isBefore(slotEnd) && resEnd.isAfter(slotStart)) {
                    if ("APPROVED".equals(reservation.getStatus())) {
                        isBooked = true;
                    } else if ("PENDING".equals(reservation.getStatus())) {
                        isPending = true;
                    }
                    bookedBy = reservation.getUserName() != null ? reservation.getUserName() : "未知";
                    purpose = reservation.getPurpose();
                    status = reservation.getStatus();
                }
            }

            slotInfo.put("booked", isBooked);
            slotInfo.put("pending", isPending);
            slotInfo.put("bookedBy", bookedBy);
            slotInfo.put("purpose", purpose);
            slotInfo.put("status", status);
            timeSlots.add(slotInfo);
        }

        lab.setTimeSlots(timeSlots);
        return lab;
    }

    public Lab getLabWithTimeSlots(Long labId, String dateStr, Long currentUserId) {
        Lab lab = this.getById(labId);
        if (lab == null) {
            return null;
        }

        LocalDate queryDate = (dateStr != null && !dateStr.isEmpty())
                ? LocalDate.parse(dateStr)
                : LocalDate.now();

        LambdaQueryWrapper<LabReservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReservation::getLabId, labId)
                .eq(LabReservation::getReservationDate, queryDate)
                .ne(LabReservation::getStatus, "CANCELLED");

        List<LabReservation> reservations = labReservationService.list(wrapper);

        List<Map<String, Object>> timeSlots = new ArrayList<>();
        String[][] slots = {
                {"08:00-10:00", "08:00:00", "10:00:00"},
                {"10:00-12:00", "10:00:00", "12:00:00"},
                {"14:00-16:00", "14:00:00", "16:00:00"},
                {"16:00-18:00", "16:00:00", "18:00:00"},
                {"19:00-21:00", "19:00:00", "21:00:00"}
        };

        for (String[] slot : slots) {
            Map<String, Object> slotInfo = new HashMap<>();
            slotInfo.put("timeSlot", slot[0]);
            slotInfo.put("startTime", slot[1]);
            slotInfo.put("endTime", slot[2]);

            boolean isBooked = false;
            boolean isPending = false;
            String bookedBy = "";
            String purpose = "";
            String status = "";

            LocalTime slotStart = LocalTime.parse(slot[1]);
            LocalTime slotEnd = LocalTime.parse(slot[2]);

            for (LabReservation reservation : reservations) {
                LocalTime resStart = reservation.getStartTime().toLocalTime();
                LocalTime resEnd = reservation.getEndTime().toLocalTime();

                if (resStart.isBefore(slotEnd) && resEnd.isAfter(slotStart)) {
                    if ("APPROVED".equals(reservation.getStatus())) {
                        isBooked = true;
                    } else if ("PENDING".equals(reservation.getStatus())) {
                        if (currentUserId != null && currentUserId.equals(reservation.getUserId())) {
                            isPending = true;
                        }
                    }
                    bookedBy = reservation.getUserName() != null ? reservation.getUserName() : "未知";
                    purpose = reservation.getPurpose();
                    status = reservation.getStatus();
                }
            }

            slotInfo.put("booked", isBooked);
            slotInfo.put("pending", isPending);
            slotInfo.put("bookedBy", bookedBy);
            slotInfo.put("purpose", purpose);
            slotInfo.put("status", status);
            timeSlots.add(slotInfo);
        }

        lab.setTimeSlots(timeSlots);
        return lab;
    }

    public Lab getLabWithTimeSlots(Long labId, String dateStr, Long currentUserId, Integer currentUserType) {
        Lab lab = this.getById(labId);
        if (lab == null) {
            return null;
        }

        LocalDate queryDate = (dateStr != null && !dateStr.isEmpty())
                ? LocalDate.parse(dateStr)
                : LocalDate.now();

        LambdaQueryWrapper<LabReservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReservation::getLabId, labId)
                .eq(LabReservation::getReservationDate, queryDate)
                .ne(LabReservation::getStatus, "CANCELLED");

        List<LabReservation> reservations = labReservationService.list(wrapper);

        List<Map<String, Object>> timeSlots = new ArrayList<>();
        String[][] slots = {
                {"08:00-10:00", "08:00:00", "10:00:00"},
                {"10:00-12:00", "10:00:00", "12:00:00"},
                {"14:00-16:00", "14:00:00", "16:00:00"},
                {"16:00-18:00", "16:00:00", "18:00:00"},
                {"19:00-21:00", "19:00:00", "21:00:00"}
        };

        for (String[] slot : slots) {
            Map<String, Object> slotInfo = new HashMap<>();
            slotInfo.put("timeSlot", slot[0]);
            slotInfo.put("startTime", slot[1]);
            slotInfo.put("endTime", slot[2]);

            boolean isBooked = false;
            boolean isPending = false;
            String bookedBy = "";
            String purpose = "";
            String status = "";

            LocalTime slotStart = LocalTime.parse(slot[1]);
            LocalTime slotEnd = LocalTime.parse(slot[2]);

            for (LabReservation reservation : reservations) {
                LocalTime resStart = reservation.getStartTime().toLocalTime();
                LocalTime resEnd = reservation.getEndTime().toLocalTime();

                if (resStart.isBefore(slotEnd) && resEnd.isAfter(slotStart)) {
                    if ("APPROVED".equals(reservation.getStatus())) {
                        isBooked = true;
                    } else if ("PENDING".equals(reservation.getStatus())) {
                        if (currentUserId != null && currentUserType != null 
                                && currentUserId.equals(reservation.getUserId()) 
                                && currentUserType.equals(reservation.getUserType())) {
                            isPending = true;
                        }
                    }
                    bookedBy = reservation.getUserName() != null ? reservation.getUserName() : "未知";
                    purpose = reservation.getPurpose();
                    status = reservation.getStatus();
                }
            }

            slotInfo.put("booked", isBooked);
            slotInfo.put("pending", isPending);
            slotInfo.put("bookedBy", bookedBy);
            slotInfo.put("purpose", purpose);
            slotInfo.put("status", status);
            timeSlots.add(slotInfo);
        }

        lab.setTimeSlots(timeSlots);
        return lab;
    }

    public List<Lab> getReservationStatus(String dateStr) {
        List<Lab> allLabs = this.list();
        LocalDate queryDate = (dateStr != null && !dateStr.isEmpty())
                ? LocalDate.parse(dateStr)
                : LocalDate.now();

        String[][] slots = {
                {"08:00-10:00", "08:00:00", "10:00:00"},
                {"10:00-12:00", "10:00:00", "12:00:00"},
                {"14:00-16:00", "14:00:00", "16:00:00"},
                {"16:00-18:00", "16:00:00", "18:00:00"},
                {"19:00-21:00", "19:00:00", "21:00:00"}
        };

        for (Lab lab : allLabs) {
            LambdaQueryWrapper<LabReservation> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(LabReservation::getLabId, lab.getId())
                    .eq(LabReservation::getReservationDate, queryDate)
                    .ne(LabReservation::getStatus, "CANCELLED");

            List<LabReservation> reservations = labReservationService.list(wrapper);

            List<Map<String, Object>> timeSlots = new ArrayList<>();

            for (String[] slot : slots) {
                Map<String, Object> slotInfo = new HashMap<>();
                slotInfo.put("timeSlot", slot[0]);

                boolean isBooked = false;
                boolean isPending = false;
                LocalTime slotStart = LocalTime.parse(slot[1]);
                LocalTime slotEnd = LocalTime.parse(slot[2]);

                for (LabReservation res : reservations) {
                    if (res.getStartTime() == null || res.getEndTime() == null) continue;

                    LocalTime resStart = res.getStartTime().toLocalTime();
                    LocalTime resEnd = res.getEndTime().toLocalTime();

                    if (resStart.isBefore(slotEnd) && resEnd.isAfter(slotStart)) {
                        if ("APPROVED".equals(res.getStatus())) isBooked = true;
                        if ("PENDING".equals(res.getStatus())) isPending = true;
                    }
                }

                slotInfo.put("booked", isBooked);
                slotInfo.put("pending", isPending);
                timeSlots.add(slotInfo);
            }

            lab.setTimeSlots(timeSlots);
        }

        return allLabs;
    }

    public List<Map<String, Object>> getReservationStatusByDate(String date) {
        List<Lab> labs = this.list();
        List<Map<String, Object>> result = new ArrayList<>();

        for (Lab lab : labs) {
            Map<String, Object> labData = new HashMap<>();
            labData.put("id", lab.getId());
            labData.put("labName", lab.getLabName());

            List<Map<String, Object>> timeSlots = new ArrayList<>();
            String[][] slots = {
                    {"08:00-10:00", "08:00:00", "10:00:00"},
                    {"10:00-12:00", "10:00:00", "12:00:00"},
                    {"14:00-16:00", "14:00:00", "16:00:00"},
                    {"16:00-18:00", "16:00:00", "18:00:00"},
                    {"19:00-21:00", "19:00:00", "21:00:00"}
            };

            LambdaQueryWrapper<LabReservation> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(LabReservation::getLabId, lab.getId())
                    .eq(LabReservation::getReservationDate, date)
                    .ne(LabReservation::getStatus, "CANCELLED");
            List<LabReservation> reservations = reservationMapper.selectList(wrapper);

            for (String[] slot : slots) {
                Map<String, Object> slotData = new HashMap<>();
                slotData.put("timeSlot", slot[0]);

                LocalTime slotStart = LocalTime.parse(slot[1]);
                LocalTime slotEnd = LocalTime.parse(slot[2]);

                boolean isBooked = false;
                boolean isPending = false;

                for (LabReservation res : reservations) {
                    if (res.getStartTime() == null || res.getEndTime() == null) continue;

                    LocalTime resStart = res.getStartTime().toLocalTime();
                    LocalTime resEnd = res.getEndTime().toLocalTime();

                    if (resStart.isBefore(slotEnd) && resEnd.isAfter(slotStart)) {
                        if ("APPROVED".equals(res.getStatus())) isBooked = true;
                        if ("PENDING".equals(res.getStatus())) isPending = true;
                    }
                }

                slotData.put("pending", isPending);
                slotData.put("booked", isBooked);
                timeSlots.add(slotData);
            }

            labData.put("timeSlots", timeSlots);
            result.add(labData);
        }

        return result;
    }

    public List<Map<String, Object>> getLast7DaysTrend() {
        List<Map<String, Object>> trend = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            String dateStr = date.toString();

            LambdaQueryWrapper<LabReservation> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(LabReservation::getReservationDate, dateStr)
                    .in(LabReservation::getStatus, "APPROVED", "PENDING");

            long count = reservationMapper.selectCount(wrapper);

            Map<String, Object> data = new HashMap<>();
            data.put("date", dateStr);
            data.put("count", count);
            trend.add(data);
        }

        return trend;
    }
}
