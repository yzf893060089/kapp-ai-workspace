package com.kapp.trade.interfaces.client;

import com.kapp.trade.application.dto.AdminDtos.AdminCreateOrderResponse;
import com.kapp.trade.application.dto.ClientDtos.*;
import com.kapp.trade.application.service.FulfillmentAppService;
import com.kapp.trade.application.service.TradeOrderAppService;
import com.kapp.trade.common.ApiResponse;
import com.kapp.trade.common.PageResult;
import com.kapp.trade.infrastructure.persistence.po.TradeOrderPO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ClientOrderController {

    public record CheckoutHttpRequest(
            @NotBlank(message = "planCode 不能为空") String planCode,
            @NotBlank(message = "channel 不能为空") String channel,
            @NotBlank(message = "idempotencyKey 不能为空") String idempotencyKey,
            String returnUrl,
            String remark
    ) {}

    private final TradeOrderAppService orderAppService;
    private final FulfillmentAppService fulfillmentAppService;

    public ClientOrderController(TradeOrderAppService orderAppService,
                                 FulfillmentAppService fulfillmentAppService) {
        this.orderAppService = orderAppService;
        this.fulfillmentAppService = fulfillmentAppService;
    }

    // ---- C-end /api/capp/v1 ----

    @GetMapping("/api/capp/v1/orders")
    public ApiResponse<PageResult<OrderView>> listOrders(
            @RequestParam(required = false) String orderStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            HttpServletRequest request) {
        ClientContext ctx = ClientContext.requireUser(request);
        return ApiResponse.ok(orderAppService.listUserOrders(ctx.userId(), orderStatus, page, pageSize));
    }

    @GetMapping("/api/capp/v1/orders/{orderNo}")
    public ApiResponse<OrderView> getOrderDetail(@PathVariable String orderNo, HttpServletRequest request) {
        ClientContext ctx = ClientContext.requireUser(request);
        return ApiResponse.ok(orderAppService.getUserOrderDetail(ctx.userId(), orderNo));
    }

    @PostMapping("/api/capp/v1/orders")
    public ApiResponse<CheckoutResult> checkout(@Valid @RequestBody CheckoutHttpRequest body, HttpServletRequest request) {
        ClientContext ctx = ClientContext.requireUser(request);
        return ApiResponse.ok(orderAppService.checkout(new CheckoutCommand(
                ctx.userId(), ctx.userNickname(), ctx.clientPlatform(),
                body.planCode(), body.channel(), body.idempotencyKey(), body.returnUrl(), body.remark()
        )));
    }

    @PostMapping("/api/capp/v1/orders/{orderNo}/cancel")
    public ApiResponse<PaySyncResult> cancelOrder(@PathVariable String orderNo, HttpServletRequest request) {
        ClientContext ctx = ClientContext.requireUser(request);
        return ApiResponse.ok(orderAppService.cancelByUser(ctx.userId(), orderNo));
    }

    @PostMapping("/api/capp/v1/orders/{orderNo}/sync-status")
    public ApiResponse<PaySyncResult> syncStatus(@PathVariable String orderNo, HttpServletRequest request) {
        ClientContext ctx = ClientContext.requireUser(request);
        return ApiResponse.ok(orderAppService.syncPaymentStatus(ctx.userId(), orderNo));
    }

    @PostMapping("/api/capp/v1/iap/apple/verify")
    public ApiResponse<OrderView> verifyApple(@Valid @RequestBody VerifyAppleCommand body, HttpServletRequest request) {
        ClientContext ctx = ClientContext.requireUser(request);
        return ApiResponse.ok(fulfillmentAppService.verifyAppleIap(ctx.userId(), body));
    }

    @PostMapping("/api/capp/v1/iap/google/verify")
    public ApiResponse<OrderView> verifyGoogle(@Valid @RequestBody VerifyGoogleCommand body, HttpServletRequest request) {
        ClientContext ctx = ClientContext.requireUser(request);
        return ApiResponse.ok(fulfillmentAppService.verifyGooglePlay(ctx.userId(), body));
    }

    @PostMapping("/api/capp/v1/iap/restore")
    public ApiResponse<RestoreResult> restore(@Valid @RequestBody RestoreIapCommand body, HttpServletRequest request) {
        ClientContext ctx = ClientContext.requireUser(request);
        return ApiResponse.ok(fulfillmentAppService.restoreIapPurchases(ctx.userId(), body));
    }

    // ---- Backward-compatible /api/trade/v1 endpoints ----

    @PostMapping("/api/trade/v1/orders")
    public ApiResponse<AdminCreateOrderResponse> createLegacyOrder(@Valid @RequestBody LegacyCreateOrderRequest body) {
        return ApiResponse.ok(orderAppService.createLegacyOrder(body));
    }

    @PostMapping("/api/trade/v1/iap/apple/verify")
    public ApiResponse<TradeOrderPO> verifyLegacyApple(@Valid @RequestBody LegacyAppleVerifyRequest body) {
        OrderView view = fulfillmentAppService.verifyAppleIap(body.userId(), new VerifyAppleCommand(
                body.orderNo(), body.productId(), body.transactionId(),
                body.originalTransactionId(), body.signedTransactionInfo()
        ));
        return ApiResponse.ok(orderAppService.findOrderPO(view.orderNo()));
    }

    @PostMapping("/api/trade/v1/iap/google/verify")
    public ApiResponse<TradeOrderPO> verifyLegacyGoogle(@Valid @RequestBody LegacyGoogleVerifyRequest body) {
        OrderView view = fulfillmentAppService.verifyGooglePlay(body.userId(), new VerifyGoogleCommand(
                body.orderNo(), body.productId(), body.purchaseToken(),
                body.googleOrderId(), body.packageName()
        ));
        return ApiResponse.ok(orderAppService.findOrderPO(view.orderNo()));
    }
}
