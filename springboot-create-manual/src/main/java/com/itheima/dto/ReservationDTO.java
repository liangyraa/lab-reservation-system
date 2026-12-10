package com.itheima.dto;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ReservationDTO {
    private Long labId;
    private LocalDate reservationDate;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String purpose;
}
