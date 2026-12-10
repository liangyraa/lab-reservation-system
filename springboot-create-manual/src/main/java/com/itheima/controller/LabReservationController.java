package com.itheima.controller;

import com.itheima.common.QRCodeUtils;
import com.itheima.common.Result;
import com.itheima.dto.ReservationDTO;
import com.itheima.entity.Lab;
import com.itheima.entity.LabReservation;
import com.itheima.entity.Student;
import com.itheima.entity.Teacher;
import com.itheima.service.AdminService;
import com.itheima.service.LabReservationService;
import com.itheima.service.LabService;
import com.itheima.service.StudentService;
import com.itheima.service.TeacherService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reservations")
public class LabReservationController {

    @Autowired
    private LabReservationService reservationService;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private LabService labService;

    @Autowired
    private AdminService adminService;

    @GetMapping
    public Result<List<LabReservation>> getAllReservations(@RequestParam(required = false) String tab) {
        List<LabReservation> list = reservationService.getReservationsByTab(tab);
        reservationService.fillLabAndUserInfo(list);
        return Result.success(list);
    }

    @GetMapping("/preview")
    public Result<List<LabReservation>> previewReservations(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) String userName) {
        
        List<LabReservation> reservations = reservationService.getReservationsForExport(startDate, endDate, userName);
        reservationService.fillLabAndUserInfo(reservations);
        return Result.success(reservations);
    }

    @GetMapping("/export")
    public void exportReservations(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) String userName,
            HttpServletResponse response) throws IOException {
        
        List<LabReservation> reservations = reservationService.getReservationsForExport(startDate, endDate, userName);
        reservationService.fillLabAndUserInfo(reservations);
        
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("预约记录");
        
        Row headerRow = sheet.createRow(0);
        String[] headers = {"序号", "实验室名称", "预约人", "预约日期", "开始时间", "结束时间", "预约目的", "状态", "创建时间"};
        
        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
        
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
        
        int rowNum = 1;
        for (LabReservation reservation : reservations) {
            Row row = sheet.createRow(rowNum++);
            
            row.createCell(0).setCellValue(rowNum - 1);
            row.createCell(1).setCellValue(reservation.getLabName() != null ? reservation.getLabName() : "");
            row.createCell(2).setCellValue(reservation.getUserName() != null ? reservation.getUserName() : "");
            row.createCell(3).setCellValue(reservation.getReservationDate() != null ? reservation.getReservationDate().format(dateFormatter) : "");
            row.createCell(4).setCellValue(reservation.getStartTime() != null ? reservation.getStartTime().format(timeFormatter) : "");
            row.createCell(5).setCellValue(reservation.getEndTime() != null ? reservation.getEndTime().format(timeFormatter) : "");
            row.createCell(6).setCellValue(reservation.getPurpose() != null ? reservation.getPurpose() : "");
            
            String statusText = "";
            if ("PENDING".equals(reservation.getStatus())) {
                statusText = "待审批";
            } else if ("APPROVED".equals(reservation.getStatus())) {
                statusText = "已通过";
            } else if ("REJECTED".equals(reservation.getStatus())) {
                statusText = "已拒绝";
            } else if ("CANCELLED".equals(reservation.getStatus())) {
                statusText = "已取消";
            }
            row.createCell(7).setCellValue(statusText);
            row.createCell(8).setCellValue(reservation.getCreateTime() != null ? reservation.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "");
        }
        
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
        
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=reservation_export_" + System.currentTimeMillis() + ".xlsx");
        
        OutputStream outputStream = response.getOutputStream();
        workbook.write(outputStream);
        workbook.close();
        outputStream.flush();
        outputStream.close();
    }

    @GetMapping("/export-approval/{id}")
    public void exportApprovalForm(@PathVariable Long id, HttpServletResponse response) throws IOException {
        LabReservation reservation = reservationService.getById(id);
        if (reservation == null) {
            response.setStatus(404);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":404,\"message\":\"预约记录不存在\"}");
            return;
        }
        
        if (!"APPROVED".equals(reservation.getStatus())) {
            response.setStatus(400);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":400,\"message\":\"只能导出已通过的预约审批单\"}");
            return;
        }
        
        reservationService.fillLabAndUserInfo(List.of(reservation));
        
        Lab lab = null;
        if (reservation.getLabId() != null) {
            lab = labService.getById(reservation.getLabId());
        }
        
        String approverName = "";
        if (reservation.getApproverId() != null) {
            com.itheima.entity.Admin approver = adminService.getById(reservation.getApproverId());
            if (approver != null) {
                approverName = approver.getName();
            }
        }
        
        String qrContent = String.format("预约编号:%d|实验室:%s|日期:%s|时段:%s-%s|用途:%s",
                reservation.getId(),
                reservation.getLabName(),
                reservation.getReservationDate(),
                reservation.getStartTime().toLocalTime(),
                reservation.getEndTime().toLocalTime(),
                reservation.getPurpose());
        
        String qrCodeFileName = "qr_" + id + ".png";
        String qrCodePath = System.getProperty("java.io.tmpdir") + File.separator + qrCodeFileName;
        QRCodeUtils.generateQRCode(qrContent, qrCodePath, 200, 200);
        
        try {
            response.setContentType("application/pdf");
            response.setCharacterEncoding("UTF-8");
            String fileName = "approval_form_" + reservation.getId() + ".pdf";
            response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"; filename*=UTF-8''" + java.net.URLEncoder.encode(fileName, "UTF-8"));
            
            OutputStream outputStream = response.getOutputStream();
            com.itextpdf.kernel.pdf.PdfWriter writer = new com.itextpdf.kernel.pdf.PdfWriter(outputStream);
            com.itextpdf.kernel.pdf.PdfDocument pdfDocument = new com.itextpdf.kernel.pdf.PdfDocument(writer);
            pdfDocument.setDefaultPageSize(com.itextpdf.kernel.geom.PageSize.A4);
            com.itextpdf.layout.Document document = new com.itextpdf.layout.Document(pdfDocument);
            
            com.itextpdf.kernel.font.PdfFont chineseFont = com.itextpdf.kernel.font.PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H");
            
            com.itextpdf.layout.element.Paragraph title = new com.itextpdf.layout.element.Paragraph("实验室预约审批单")
                    .setFont(chineseFont)
                    .setFontSize(20)
                    .setBold()
                    .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER)
                    .setMarginBottom(20);
            document.add(title);
            
            com.itextpdf.layout.element.Table table = new com.itextpdf.layout.element.Table(com.itextpdf.layout.properties.UnitValue.createPercentArray(new float[]{30, 70}))
                    .useAllAvailableWidth()
                    .setMarginBottom(20);
            
            String[][] fields = {
                    {"预约编号", String.valueOf(reservation.getId())},
                    {"预约人", reservation.getUserName() != null ? reservation.getUserName() : ""},
                    {"实验室", reservation.getLabName() != null ? reservation.getLabName() : ""},
                    {"实验室位置", lab != null ? lab.getLocation() : ""},
                    {"预约日期", reservation.getReservationDate() != null ? reservation.getReservationDate().toString() : ""},
                    {"使用时段", reservation.getStartTime() != null ? reservation.getStartTime().toLocalTime().toString() + " - " + reservation.getEndTime().toLocalTime().toString() : ""},
                    {"预约用途", reservation.getPurpose() != null ? reservation.getPurpose() : ""}
            };
            
            for (String[] field : fields) {
                com.itextpdf.layout.element.Cell labelCell = new com.itextpdf.layout.element.Cell()
                        .add(new com.itextpdf.layout.element.Paragraph(field[0])
                                .setFont(chineseFont)
                                .setFontSize(12)
                                .setBold())
                        .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER)
                        .setPadding(8)
                        .setBorder(null);
                
                com.itextpdf.layout.element.Cell valueCell = new com.itextpdf.layout.element.Cell()
                        .add(new com.itextpdf.layout.element.Paragraph(field[1])
                                .setFont(chineseFont)
                                .setFontSize(12))
                        .setPadding(8)
                        .setBorder(null);
                
                table.addCell(labelCell);
                table.addCell(valueCell);
            }
            
            com.itextpdf.layout.element.Cell qrLabelCell = new com.itextpdf.layout.element.Cell()
                    .add(new com.itextpdf.layout.element.Paragraph("审批二维码")
                            .setFont(chineseFont)
                            .setFontSize(12)
                            .setBold())
                    .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER)
                    .setPadding(8)
                    .setBorder(null);
            
            File qrFile = new File(qrCodePath);
            com.itextpdf.layout.element.Cell qrValueCell = new com.itextpdf.layout.element.Cell()
                    .setPadding(8)
                    .setBorder(null)
                    .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER);
            
            if (qrFile.exists()) {
                com.itextpdf.io.image.ImageData imageData = com.itextpdf.io.image.ImageDataFactory.create(qrCodePath);
                com.itextpdf.layout.element.Image qrImage = new com.itextpdf.layout.element.Image(imageData)
                        .setWidth(160)
                        .setHeight(160);
                qrValueCell.add(qrImage);
            }
            
            table.addCell(qrLabelCell);
            table.addCell(qrValueCell);
            
            document.add(table);
            
            com.itextpdf.layout.element.Paragraph signPara = new com.itextpdf.layout.element.Paragraph("审批人：" + (approverName != null && !approverName.isEmpty() ? approverName : "未指定"))
                    .setFont(chineseFont)
                    .setFontSize(12)
                    .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.LEFT)
                    .setMarginTop(20)
                    .setMarginLeft(350);
            document.add(signPara);
            
            String approvalTime = reservation.getApprovalTime() != null ? 
                    reservation.getApprovalTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "";
            com.itextpdf.layout.element.Paragraph datePara = new com.itextpdf.layout.element.Paragraph("审批时间：" + approvalTime)
                    .setFont(chineseFont)
                    .setFontSize(12)
                    .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.LEFT)
                    .setMarginTop(5)
                    .setMarginLeft(350);
            document.add(datePara);
            
            String sealPath = "uploads/seal/";
            File sealDir = new File(sealPath);
            if (sealDir.exists()) {
                File[] sealFiles = sealDir.listFiles((dir, name) -> name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg"));
                if (sealFiles != null && sealFiles.length > 0) {
                    com.itextpdf.io.image.ImageData sealImageData = com.itextpdf.io.image.ImageDataFactory.create(sealFiles[0].getAbsolutePath());
                    com.itextpdf.layout.element.Image sealImage = new com.itextpdf.layout.element.Image(sealImageData)
                            .setWidth(120)
                            .setHeight(120)
                            .setFixedPosition(400, 200)
                            .setOpacity(0.7f);
                    document.add(sealImage);
                }
            }
            
            document.close();
            outputStream.flush();
            outputStream.close();
            
        } finally {
            File qrFile = new File(qrCodePath);
            if (qrFile.exists()) {
                qrFile.delete();
            }
        }
    }

    @GetMapping("/export-approval-img/{id}")
    public void exportApprovalFormImage(@PathVariable Long id, HttpServletResponse response) throws IOException {
        LabReservation reservation = reservationService.getById(id);
        if (reservation == null) {
            response.setStatus(404);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":404,\"message\":\"预约记录不存在\"}");
            return;
        }
        
        if (!"APPROVED".equals(reservation.getStatus())) {
            response.setStatus(400);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":400,\"message\":\"只能导出已通过的预约审批单\"}");
            return;
        }
        
        reservationService.fillLabAndUserInfo(List.of(reservation));
        
        Lab lab = null;
        if (reservation.getLabId() != null) {
            lab = labService.getById(reservation.getLabId());
        }
        
        String approverName = "";
        if (reservation.getApproverId() != null) {
            com.itheima.entity.Admin approver = adminService.getById(reservation.getApproverId());
            if (approver != null) {
                approverName = approver.getName();
            }
        }
        
        String qrContent = String.format("预约编号:%d|实验室:%s|日期:%s|时段:%s-%s|用途:%s",
                reservation.getId(),
                reservation.getLabName(),
                reservation.getReservationDate(),
                reservation.getStartTime().toLocalTime(),
                reservation.getEndTime().toLocalTime(),
                reservation.getPurpose());
        
        String qrCodeFileName = "qr_" + id + ".png";
        String qrCodePath = System.getProperty("java.io.tmpdir") + File.separator + qrCodeFileName;
        QRCodeUtils.generateQRCode(qrContent, qrCodePath, 200, 200);
        
        try {
            response.setContentType("image/png");
            response.setCharacterEncoding("UTF-8");
            
            int width = 800;
            int height = 1200;
            java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g2d = image.createGraphics();
            
            g2d.setColor(java.awt.Color.WHITE);
            g2d.fillRect(0, 0, width, height);
            
            g2d.setColor(java.awt.Color.BLACK);
            java.awt.Font titleFont = new java.awt.Font("SimSun", java.awt.Font.BOLD, 28);
            g2d.setFont(titleFont);
            java.awt.FontMetrics titleMetrics = g2d.getFontMetrics();
            String title = "实验室预约审批单";
            g2d.drawString(title, (width - titleMetrics.stringWidth(title)) / 2, 60);
            
            g2d.setFont(new java.awt.Font("SimSun", java.awt.Font.PLAIN, 18));
            int y = 120;
            int leftMargin = 80;
            int lineHeight = 40;
            
            g2d.drawString("预约编号：" + reservation.getId(), leftMargin, y); y += lineHeight;
            g2d.drawString("预约人：" + (reservation.getUserName() != null ? reservation.getUserName() : ""), leftMargin, y); y += lineHeight;
            g2d.drawString("实验室：" + (reservation.getLabName() != null ? reservation.getLabName() : ""), leftMargin, y); y += lineHeight;
            g2d.drawString("实验室位置：" + (lab != null ? lab.getLocation() : ""), leftMargin, y); y += lineHeight;
            g2d.drawString("预约日期：" + (reservation.getReservationDate() != null ? reservation.getReservationDate().toString() : ""), leftMargin, y); y += lineHeight;
            g2d.drawString("使用时段：" + (reservation.getStartTime() != null ? reservation.getStartTime().toLocalTime().toString() + " - " + reservation.getEndTime().toLocalTime().toString() : ""), leftMargin, y); y += lineHeight;
            g2d.drawString("预约用途：" + (reservation.getPurpose() != null ? reservation.getPurpose() : ""), leftMargin, y); y += lineHeight + 20;
            
            g2d.drawString("审批二维码：", leftMargin, y);
            if (new File(qrCodePath).exists()) {
                java.awt.Image qrImage = javax.imageio.ImageIO.read(new File(qrCodePath));
                g2d.drawImage(qrImage, leftMargin + 150, y - 20, 120, 120, null);
            }
            y += 160;
            
            g2d.drawString("审批人：" + (approverName != null && !approverName.isEmpty() ? approverName : "未指定"), leftMargin, y); y += lineHeight;
            String approvalTime = reservation.getApprovalTime() != null ? 
                    reservation.getApprovalTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "";
            g2d.drawString("审批时间：" + approvalTime, leftMargin, y);
            
            String sealPath = "uploads/seal/";
            File sealDir = new File(sealPath);
            if (sealDir.exists()) {
                File[] sealFiles = sealDir.listFiles((dir, name) -> name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg"));
                if (sealFiles != null && sealFiles.length > 0) {
                    java.awt.Image sealImage = javax.imageio.ImageIO.read(sealFiles[0]);
                    g2d.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.7f));
                    g2d.drawImage(sealImage, leftMargin + 400, y - 150, 120, 120, null);
                }
            }
            
            g2d.dispose();
            
            OutputStream outputStream = response.getOutputStream();
            javax.imageio.ImageIO.write(image, "png", outputStream);
            outputStream.flush();
            outputStream.close();
            
        } finally {
            File qrFile = new File(qrCodePath);
            if (qrFile.exists()) {
                qrFile.delete();
            }
        }
    }

    @PostMapping
    public Result<Boolean> createReservation(@RequestBody ReservationDTO dto, HttpServletRequest request) {
        try {
            Object userIdObj = request.getAttribute("userId");
            Long userId = userIdObj instanceof Number ? ((Number) userIdObj).longValue() : null;
            String username = (String) request.getAttribute("username");
            String role = (String) request.getAttribute("role");
            
            if (userId == null) {
                return Result.error("用户未登录");
            }
            
            Integer userType = getUserTypeByRole(role);
            if (userType == null) {
                return Result.error("用户类型不正确");
            }
            
            Lab lab = labService.getById(dto.getLabId());
            if (lab == null) {
                return Result.error("实验室不存在");
            }
            if (lab.getStatus() != null && lab.getStatus() != 1) {
                return Result.error("该实验室已被禁用，无法预约");
            }
            
            boolean success = reservationService.submitReservation(userId, username, dto, userType);
            return Result.success(success);
        } catch (Exception e) {
            return Result.error("预约失败：" + e.getMessage());
        }
    }

    @GetMapping("/my")
    public Result<List<LabReservation>> getMyReservations(HttpServletRequest request) {
        try {
            Object userIdObj = request.getAttribute("userId");
            Long userId = userIdObj instanceof Number ? ((Number) userIdObj).longValue() : null;
            String role = (String) request.getAttribute("role");
            
            if (userId == null) {
                return Result.success(List.of());
            }
            
            Integer userType = getUserTypeByRole(role);
            if (userType == null) {
                return Result.success(List.of());
            }
            
            List<LabReservation> list = reservationService.findReservationsByApplicant(userId, userType);
            reservationService.fillLabAndUserInfo(list);
            return Result.success(list);
        } catch (Exception e) {
            return Result.error("加载预约记录失败：" + e.getMessage());
        }
    }

    @PostMapping("/cancel/{id}")
    public Result<Boolean> cancelReservation(@PathVariable Long id, HttpServletRequest request) {
        try {
            Object userIdObj = request.getAttribute("userId");
            Long userId = userIdObj instanceof Number ? ((Number) userIdObj).longValue() : null;
            String role = (String) request.getAttribute("role");
            
            LabReservation reservation = reservationService.getById(id);
            if (reservation == null) {
                return Result.error("预约记录不存在");
            }
            
            if (!"PENDING".equals(reservation.getStatus())) {
                return Result.error("只能取消待审批的预约");
            }
            
            if (userId == null || !userId.equals(reservation.getUserId())) {
                return Result.error("无权操作此预约");
            }
            
            reservation.setStatus("CANCELLED");
            reservation.setUpdateTime(java.time.LocalDateTime.now());
            boolean success = reservationService.updateById(reservation);
            return Result.success(success);
        } catch (Exception e) {
            return Result.error("取消失败：" + e.getMessage());
        }
    }

    @PostMapping("/review")
    public Result<Boolean> reviewReservation(
            @RequestBody Map<String, Object> params,
            HttpServletRequest request) {
        try {
            Long id = params.get("id") != null ? Long.parseLong(params.get("id").toString()) : null;
            Integer status = params.get("status") != null ? Integer.parseInt(params.get("status").toString()) : null;
            String rejectReason = params.get("rejectReason") != null ? params.get("rejectReason").toString() : null;
            
            Object userIdObj = request.getAttribute("userId");
            Long approverId = userIdObj instanceof Number ? ((Number) userIdObj).longValue() : null;
            
            if (approverId == null) {
                return Result.error("用户未登录");
            }
            
            boolean success = reservationService.reviewReservation(id, approverId, status, rejectReason);
            return Result.success(success);
        } catch (Exception e) {
            return Result.error("审批失败：" + e.getMessage());
        }
    }

    private Integer getUserTypeByRole(String role) {
        if ("TEACHER".equals(role)) {
            return 2;
        } else if ("STUDENT".equals(role)) {
            return 1;
        } else if ("ADMIN".equals(role)) {
            return 0;
        }
        return null;
    }
}