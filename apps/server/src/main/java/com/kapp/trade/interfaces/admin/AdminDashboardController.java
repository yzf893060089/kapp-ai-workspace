package com.kapp.trade.interfaces.admin;

import com.kapp.trade.application.service.AdminQueryAppService;
import com.kapp.trade.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/v1/dashboard")
public class AdminDashboardController {

    private final AdminQueryAppService adminQueryAppService;

    public AdminDashboardController(AdminQueryAppService adminQueryAppService) {
        this.adminQueryAppService = adminQueryAppService;
    }

    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        return ApiResponse.ok(adminQueryAppService.getDashboardOverview());
    }
}
