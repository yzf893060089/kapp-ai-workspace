package com.kapp.trade.interfaces.admin;

import com.kapp.trade.application.dto.AdminDtos.CancelSubscriptionRequest;
import com.kapp.trade.application.service.SubscriptionAppService;
import com.kapp.trade.common.ApiResponse;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.infrastructure.persistence.po.SubscriptionPO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/v1/subscriptions")
public class AdminSubscriptionController {

    private final SubscriptionAppService subscriptionAppService;

    public AdminSubscriptionController(SubscriptionAppService subscriptionAppService) {
        this.subscriptionAppService = subscriptionAppService;
    }

    @GetMapping
    public ApiResponse<PageResult<SubscriptionPO>> list(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(subscriptionAppService.queryAdminList(userId, channel, status, page, pageSize));
    }

    @PostMapping("/{subscriptionNo}/simulate-renewal")
    public ApiResponse<SubscriptionPO> simulateRenewal(@PathVariable String subscriptionNo) {
        return ApiResponse.ok(subscriptionAppService.simulateRenewal(subscriptionNo));
    }

    @PostMapping("/{subscriptionNo}/cancel")
    public ApiResponse<SubscriptionPO> cancel(
            @PathVariable String subscriptionNo,
            @RequestBody(required = false) CancelSubscriptionRequest request) {
        String reason = request != null ? request.reason() : null;
        return ApiResponse.ok(subscriptionAppService.cancelByAdmin(subscriptionNo, reason));
    }
}
