package com.kapp.trade.interfaces.client;

import com.kapp.trade.application.dto.ClientDtos.CatalogView;
import com.kapp.trade.application.dto.ClientDtos.ChannelView;
import com.kapp.trade.application.service.CatalogAppService;
import com.kapp.trade.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/capp/v1")
public class ClientCatalogController {

    private final CatalogAppService catalogAppService;

    public ClientCatalogController(CatalogAppService catalogAppService) {
        this.catalogAppService = catalogAppService;
    }

    @GetMapping("/plans")
    public ApiResponse<CatalogView> listPlans(HttpServletRequest request) {
        ClientContext ctx = ClientContext.optionalUser(request);
        return ApiResponse.ok(catalogAppService.getClientCatalog(ctx.userId(), ctx.clientPlatform()));
    }

    @GetMapping("/channels")
    public ApiResponse<List<ChannelView>> listChannels(HttpServletRequest request) {
        ClientContext ctx = ClientContext.optionalUser(request);
        return ApiResponse.ok(catalogAppService.listClientChannels(ctx.clientPlatform()));
    }
}
