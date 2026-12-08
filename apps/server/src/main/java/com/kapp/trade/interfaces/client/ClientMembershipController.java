package com.kapp.trade.interfaces.client;

import com.kapp.trade.application.dto.AdminDtos.CancelSubscriptionRequest;
import com.kapp.trade.application.dto.ClientDtos.MembershipView;
import com.kapp.trade.application.dto.ClientDtos.SubscriptionView;
import com.kapp.trade.application.service.FulfillmentAppService;
import com.kapp.trade.application.service.SubscriptionAppService;
import com.kapp.trade.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/capp/v1")
public class ClientMembershipController {

    private final FulfillmentAppService fulfillmentAppService;
    private final SubscriptionAppService subscriptionAppService;

    public ClientMembershipController(FulfillmentAppService fulfillmentAppService,
                                      SubscriptionAppService subscriptionAppService) {
        this.fulfillmentAppService = fulfillmentAppService;
        this.subscriptionAppService = subscriptionAppService;
    }

    @GetMapping("/membership")
    public ApiResponse<MembershipView> getMembership(HttpServletRequest request) {
        ClientContext ctx = ClientContext.requireUser(request);
        return ApiResponse.ok(fulfillmentAppService.buildMembershipView(ctx.userId()));
    }

    @PostMapping("/subscriptions/{subscriptionNo}/cancel")
    public ApiResponse<SubscriptionView> cancelSubscription(
            @PathVariable String subscriptionNo,
            @RequestBody(required = false) CancelSubscriptionRequest body,
            HttpServletRequest request) {
        ClientContext ctx = ClientContext.requireUser(request);
        String reason = body != null ? body.reason() : null;
        return ApiResponse.ok(subscriptionAppService.cancelByUser(ctx.userId(), subscriptionNo, reason));
    }
}
