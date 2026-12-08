package com.kapp.trade.interfaces.admin;

import com.kapp.trade.application.service.AdminQueryAppService;
import com.kapp.trade.common.ApiResponse;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.infrastructure.persistence.po.UserEntitlementPO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/v1/entitlements")
public class AdminEntitlementController {

    private final AdminQueryAppService adminQueryAppService;

    public AdminEntitlementController(AdminQueryAppService adminQueryAppService) {
        this.adminQueryAppService = adminQueryAppService;
    }

    @GetMapping
    public ApiResponse<PageResult<UserEntitlementPO>> list(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(adminQueryAppService.queryEntitlements(userId, status, page, pageSize));
    }
}
