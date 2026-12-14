package com.itheima.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 预约并发与冲突规则测试。
 *
 * <p>重点验证三件事：</p>
 * <ol>
 *   <li>两个管理员并发批准"同一实验室、同一时段"的两条申请时，只能有一条生效（防双批）；</li>
 *   <li>重复审批同一申请不会把状态改两次（幂等）；</li>
 *   <li>时段重叠判定的边界：首尾相接不算冲突，有任何交叠都算冲突。</li>
 * </ol>
 *
 * <p>运行前提：本机有可访问的 MySQL，账号密码见 {@code application-test.yml}（可用环境变量覆盖）。
 * 测试使用独立库 {@code lab_reservation_test}，不会动到业务库。</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("预约审批并发与冲突规则")
class ApprovalConcurrencyTest {

    private static final Long LAB_ID = 1L;
    private static final Long APPROVER_ID = 1L;
    private static final LocalDate DATE = LocalDate.now().plusDays(1);

    @Autowired
    private LabReservationService reservationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM lab_reservation");
        jdbcTemplate.update("INSERT IGNORE INTO lab (id, lab_name, location, capacity, open_time, status) "
                + "VALUES (1, '并发测试实验室', '测试楼', 30, '08:00-21:00', 1)");
    }

    @Test
    @DisplayName("并发批准同一时段的两条申请，只应有一条通过")
    void concurrentApprovalOnlyOneWins() throws Exception {
        Long first = insertReservation(LocalTime.of(10, 0), LocalTime.of(12, 0), "PENDING", 1L);
        Long second = insertReservation(LocalTime.of(11, 0), LocalTime.of(13, 0), "PENDING", 2L);

        int threads = 2;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger conflictRejected = new AtomicInteger();

        List<Future<?>> futures = new ArrayList<>();
        for (Long id : List.of(first, second)) {
            futures.add(pool.submit(() -> {
                startGate.await();
                try {
                    if (reservationService.reviewReservation(id, APPROVER_ID, 1, null)) {
                        success.incrementAndGet();
                    }
                } catch (IllegalStateException e) {
                    conflictRejected.incrementAndGet();
                }
                return null;
            }));
        }

        startGate.countDown();
        for (Future<?> future : futures) {
            future.get(20, TimeUnit.SECONDS);
        }
        pool.shutdown();

        Integer approved = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM lab_reservation WHERE status = 'APPROVED'", Integer.class);

        assertEquals(1, approved, "同一时段只允许存在一条已通过的预约，实际：" + approved);
        assertEquals(1, success.get(), "应有且仅有一次审批成功");
        assertEquals(1, conflictRejected.get(), "另一次应被时段冲突规则拦截");
    }

    @Test
    @DisplayName("重复审批同一申请应幂等，不会重复改写状态")
    void repeatedApprovalIsIdempotent() {
        Long id = insertReservation(LocalTime.of(14, 0), LocalTime.of(16, 0), "PENDING", 1L);

        assertTrue(reservationService.reviewReservation(id, APPROVER_ID, 1, null), "首次审批应成功");
        assertFalse(reservationService.reviewReservation(id, APPROVER_ID, 1, null), "再次审批应返回 false");

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM lab_reservation WHERE id = ?", String.class, id);
        assertEquals("APPROVED", status);
    }

    @Test
    @DisplayName("时段重叠判定：首尾相接不算冲突，有交叠即冲突")
    void overlapBoundaryRules() {
        insertReservation(LocalTime.of(10, 0), LocalTime.of(12, 0), "APPROVED", 1L);

        assertTrue(reservationService.checkLabAvailable(LAB_ID, DATE, LocalTime.of(12, 0), LocalTime.of(14, 0), null),
                "12:00 起算的下一个时段不应与 10:00-12:00 冲突");

        assertFalse(reservationService.checkLabAvailable(LAB_ID, DATE, LocalTime.of(11, 0), LocalTime.of(13, 0), null),
                "11:00-13:00 与 10:00-12:00 有交叠，应判为冲突");

        assertFalse(reservationService.checkLabAvailable(LAB_ID, DATE, LocalTime.of(9, 0), LocalTime.of(10, 30), null),
                "9:00-10:30 与 10:00-12:00 有交叠，应判为冲突");

        assertTrue(reservationService.checkLabAvailable(LAB_ID, DATE, LocalTime.of(8, 0), LocalTime.of(10, 0), null),
                "8:00-10:00 与 10:00-12:00 首尾相接，不算冲突");
    }

    @Test
    @DisplayName("提交预约时若时段已被批准，应立即拒绝")
    void submitRejectsApprovedOverlap() {
        insertReservation(LocalTime.of(10, 0), LocalTime.of(12, 0), "APPROVED", 9L);

        com.itheima.dto.ReservationDTO dto = new com.itheima.dto.ReservationDTO();
        dto.setLabId(LAB_ID);
        dto.setReservationDate(DATE);
        dto.setStartTime(DATE.atTime(11, 0));
        dto.setEndTime(DATE.atTime(13, 0));
        dto.setPurpose("并发测试");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> reservationService.submitReservation(1L, "s001", dto, 1));
        assertTrue(ex.getMessage().contains("已被预约"), "提示语应说明时段已被占用，实际：" + ex.getMessage());
    }

    @Test
    @DisplayName("学生取消与管理员审批同时发生，只能有一方生效")
    void concurrentCancelAndApproveOnlyOneWins() throws Exception {
        Long id = insertReservation(LocalTime.of(9, 0), LocalTime.of(11, 0), "PENDING", 1L);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger wins = new AtomicInteger();
        AtomicInteger losses = new AtomicInteger();

        Future<?> cancelTask = pool.submit(() -> {
            startGate.await();
            try {
                if (reservationService.cancelReservation(id, 1L)) {
                    wins.incrementAndGet();
                } else {
                    losses.incrementAndGet();
                }
            } catch (IllegalStateException e) {
                losses.incrementAndGet();
            }
            return null;
        });

        Future<?> approveTask = pool.submit(() -> {
            startGate.await();
            try {
                if (reservationService.reviewReservation(id, APPROVER_ID, 1, null)) {
                    wins.incrementAndGet();
                } else {
                    losses.incrementAndGet();
                }
            } catch (IllegalStateException e) {
                losses.incrementAndGet();
            }
            return null;
        });

        startGate.countDown();
        cancelTask.get(20, TimeUnit.SECONDS);
        approveTask.get(20, TimeUnit.SECONDS);
        pool.shutdown();

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM lab_reservation WHERE id = ?", String.class, id);

        assertEquals(1, wins.get(), "取消与审批只能有一方成功，实际成功：" + wins.get());
        assertEquals(1, losses.get(), "另一方应当失败");
        assertTrue("CANCELLED".equals(status) || "APPROVED".equals(status),
                "最终状态必须是取消或通过之一，实际：" + status);
        assertFalse("PENDING".equals(status), "不能停留在待审批，说明有一方没生效");
    }

    /** 直接用 JDBC 造数据，避免被测逻辑自己先生成"合法"记录，干扰对被测行为的判断 */
    private Long insertReservation(LocalTime start, LocalTime end, String status, Long userId) {
        jdbcTemplate.update(
                "INSERT INTO lab_reservation (user_id, user_type, lab_id, reservation_date, start_time, end_time, "
                        + "purpose, status, create_time, update_time) VALUES (?, 1, ?, ?, ?, ?, ?, ?, NOW(), NOW())",
                userId, LAB_ID, DATE, DATE.atTime(start), DATE.atTime(end), "并发测试", status);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }
}
