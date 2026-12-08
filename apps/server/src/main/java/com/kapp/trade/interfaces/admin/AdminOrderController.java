package com.kapp.trade.interfaces.admin;

import com.kapp.trade.application.dto.AdminDtos.*;
import com.kapp.trade.application.service.TradeOrderAppService;
import com.kapp.trade.common.ApiResponse;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.infrastructure.persistence.po.TradeOrderPO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/v1/orders")
public class AdminOrderController {

    private final TradeOrderAppService orderAppService;

    public AdminOrderController(TradeOrderAppService orderAppService) {
        this.orderAppService = orderAppService;
    }

    @GetMapping
    public ApiResponse<PageResult<TradeOrderPO>> list(
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String orderStatus,
            @RequestParam(required = false) String billingMode,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(orderAppService.queryAdminOrders(orderNo, userId, channel, orderStatus, billingMode, page, pageSize));
    }

    @GetMapping("/{orderNo}")
    public ApiResponse<OrderDetailView> detail(@PathVariable String orderNo) {
        return ApiResponse.ok(orderAppService.getAdminOrderDetail(orderNo));
    }

    @PostMapping("/{orderNo}/close")
    public ApiResponse<TradeOrderPO> close(@PathVariable String orderNo) {
        return ApiResponse.ok(orderAppService.closeByAdmin(orderNo));
    }

    @PostMapping("/sandbox-create")
    public ApiResponse<AdminCreateOrderResponse> sandboxCreate(@Valid @RequestBody SandboxOrderRequest request) {
        return ApiResponse.ok(orderAppService.sandboxCreateAndPay(request));
    }
}
