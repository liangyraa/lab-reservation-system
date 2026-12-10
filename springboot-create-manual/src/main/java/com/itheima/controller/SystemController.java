package com.itheima.controller;

import com.itheima.common.Result;
import com.itheima.entity.IpWhitelist;
import com.itheima.service.IpWhitelistService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@RestController
@RequestMapping("/api/system")
public class SystemController {

    @Autowired
    private IpWhitelistService ipWhitelistService;

    private final String sealUploadPath = "uploads/seal/";

    @GetMapping("/seal")
    public Result getSeal() {
        try {
            File sealDir = new File(sealUploadPath);
            if (!sealDir.exists()) {
                return Result.success(null);
            }

            File[] files = sealDir.listFiles((dir, name) -> name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg"));
            if (files != null && files.length > 0) {
                String fileName = files[0].getName();
                String url = "/uploads/seal/" + fileName;
                return Result.success(url);
            }
            return Result.success(null);
        } catch (Exception e) {
            return Result.error("获取公章失败：" + e.getMessage());
        }
    }

    @PostMapping("/seal")
    public Result uploadSeal(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return Result.error("文件不能为空");
            }

            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null) {
                return Result.error("文件名无效");
            }

            String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            if (!extension.equalsIgnoreCase(".png") && !extension.equalsIgnoreCase(".jpg") && !extension.equalsIgnoreCase(".jpeg")) {
                return Result.error("只支持 PNG 或 JPG 格式");
            }

            File sealDir = new File(sealUploadPath);
            if (!sealDir.exists()) {
                sealDir.mkdirs();
            }

            File[] existingFiles = sealDir.listFiles((dir, name) -> name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg"));
            if (existingFiles != null) {
                for (File existingFile : existingFiles) {
                    existingFile.delete();
                }
            }

            String newFilename = "seal" + extension;
            Path path = Paths.get(sealUploadPath + newFilename);
            Files.write(path, file.getBytes());

            return Result.success("公章上传成功");
        } catch (IOException e) {
            return Result.error("上传失败：" + e.getMessage());
        }
    }

    @DeleteMapping("/seal")
    public Result deleteSeal() {
        try {
            File sealDir = new File(sealUploadPath);
            if (sealDir.exists()) {
                File[] files = sealDir.listFiles((dir, name) -> name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg"));
                if (files != null) {
                    for (File file : files) {
                        file.delete();
                    }
                }
            }
            return Result.success("公章删除成功");
        } catch (Exception e) {
            return Result.error("删除失败：" + e.getMessage());
        }
    }

    @GetMapping("/network-config")
    public Result getNetworkConfig(HttpServletRequest request) {
        String clientIp = com.itheima.common.IpUtils.getClientIp(request);
        
        List<IpWhitelist> allWhitelist = ipWhitelistService.list();
        boolean hasEnabled = allWhitelist.stream().anyMatch(item -> item.getStatus() == 1);

        Map<String, Object> data = new HashMap<>();
        data.put("enabled", hasEnabled);
        data.put("allowedIps", allWhitelist.stream()
                .map(IpWhitelist::getIpRange)
                .toArray());
        data.put("clientIp", clientIp);
        data.put("rejectMessage", "抱歉，您当前不在校内局域网范围内，无法访问本系统。请联系管理员获取更多信息。");

        return Result.success(data);
    }

    @PostMapping("/network-config")
    public Result saveNetworkConfig(@RequestBody Map<String, Object> config) {
        Boolean enabled = (Boolean) config.get("enabled");
        List<String> allowedIps = (List<String>) config.get("allowedIps");

        ipWhitelistService.remove(null);

        if (allowedIps != null) {
            for (String ipRange : allowedIps) {
                if (ipRange != null && !ipRange.trim().isEmpty()) {
                    IpWhitelist item = new IpWhitelist();
                    item.setIpRange(ipRange.trim());
                    item.setStatus(enabled ? 1 : 0);
                    ipWhitelistService.save(item);
                }
            }
        }

        return Result.success("配置保存成功");
    }

    @GetMapping("/check-ip")
    public Result checkIp(HttpServletRequest request) {
        String clientIp = com.itheima.common.IpUtils.getClientIp(request);
        boolean allowed = ipWhitelistService.isIpAllowed(clientIp);

        Map<String, Object> data = new HashMap<>();
        data.put("ip", clientIp);
        data.put("allowed", allowed);

        return Result.success(data);
    }
}
