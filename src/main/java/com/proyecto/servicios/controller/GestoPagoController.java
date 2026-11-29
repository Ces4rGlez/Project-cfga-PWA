package com.proyecto.servicios.controller;

import com.proyecto.servicios.entity.gestopago.ProductoEntity;
import com.proyecto.servicios.model.gestopago.EchoResponse;
import com.proyecto.servicios.model.gestopago.ValidateMeResponse;
import com.proyecto.servicios.model.request.gestopago.OtpRequestDTO;
import com.proyecto.servicios.model.request.gestopago.PagoServicioRequestDTO;
import com.proyecto.servicios.model.request.gestopago.RecargaRequestDTO;
import com.proyecto.servicios.model.request.gestopago.SendTxRequestDTO;
import com.proyecto.servicios.model.response.ApiResponse;
import com.proyecto.servicios.model.response.gestopago.HistorialCompraDTO;
import com.proyecto.servicios.model.response.gestopago.OtpResponseDTO;
import com.proyecto.servicios.model.response.gestopago.SendTxResultDTO;
import com.proyecto.servicios.service.GestoPagoCatalogService;
import com.proyecto.servicios.service.GestoPagoIntegrationService;
import com.proyecto.servicios.service.GestoPagoSendTxService;
import com.proyecto.servicios.service.HistorialCompraService;
import com.proyecto.servicios.service.ServicioLogoService;
import com.proyecto.servicios.service.TwoFactorOtpService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/gestopago")
@RequiredArgsConstructor
public class GestoPagoController {

    private final GestoPagoIntegrationService integrationService;
    private final GestoPagoCatalogService catalogService;
    private final GestoPagoSendTxService sendTxService;
    private final TwoFactorOtpService otpService;
    private final HistorialCompraService historialCompraService;
    private final ServicioLogoService servicioLogoService;

    @Operation(summary = "Solicitar código OTP de Doble Factor (2FA)")
    @PostMapping("/otp/solicitar")
    public ResponseEntity<ApiResponse<OtpResponseDTO>> solicitarOtp(
            @Valid @RequestBody OtpRequestDTO otpRequest,
            HttpServletRequest request) {

        OtpResponseDTO result = otpService.generarOtp(otpRequest);
        int code = result.isExitoso() ? 1 : 0;
        return ResponseEntity.ok(ApiResponse.<OtpResponseDTO>builder()
                .code(code)
                .message(result.getMensaje())
                .path(request.getRequestURI())
                .data(result)
                .build());
    }

    @GetMapping("/products")
    public ResponseEntity<ApiResponse<List<ProductoEntity>>> getProductList(HttpServletRequest request) {
        GestoPagoCatalogService.CatalogResult result = catalogService.getProductCatalog();
        return ResponseEntity.ok(ApiResponse.<List<ProductoEntity>>builder()
                .code(result.getCode())
                .message(result.getMessage())
                .path(request.getRequestURI())
                .data(result.getCatalog())
                .build());
    }

    @GetMapping("/sync")
    public ResponseEntity<ApiResponse<List<ProductoEntity>>> forceSync(HttpServletRequest request) {
        List<ProductoEntity> catalog = catalogService.syncCatalogFromGestoPago();
        return ResponseEntity.ok(ApiResponse.<List<ProductoEntity>>builder()
                .code(1)
                .message("Catálogo sincronizado exitosamente con GestoPago")
                .path(request.getRequestURI())
                .data(catalog)
                .build());
    }

    @GetMapping("/echo")
    public ResponseEntity<ApiResponse<EchoResponse>> sendEcho(HttpServletRequest request) {
        return ResponseEntity.ok(ApiResponse.<EchoResponse>builder()
                .code(1)
                .message("Operación exitosa")
                .path(request.getRequestURI())
                .data(integrationService.sendEcho())
                .build());
    }

    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<ValidateMeResponse>> validateMe(HttpServletRequest request) {
        return ResponseEntity.ok(ApiResponse.<ValidateMeResponse>builder()
                .code(1)
                .message("Operación exitosa")
                .path(request.getRequestURI())
                .data(integrationService.validateMe())
                .build());
    }

    @Operation(summary = "Consultar historial de transacciones exitosas del usuario autenticado")
    @GetMapping("/historial")
    public ResponseEntity<ApiResponse<List<HistorialCompraDTO>>> historial(HttpServletRequest request) {
        String correo = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        List<HistorialCompraDTO> historial = historialCompraService.obtenerHistorial(correo);
        return ResponseEntity.ok(ApiResponse.<List<HistorialCompraDTO>>builder()
                .code(1)
                .message("Historial de compras exitosas")
                .path(request.getRequestURI())
                .data(historial)
                .build());
    }

    @Operation(summary = "Realizar recarga telefónica o compra de paquete de datos")
    @PostMapping("/recargas")
    public ResponseEntity<ApiResponse<SendTxResultDTO>> recarga(
            @Valid @RequestBody RecargaRequestDTO recargaRequest,
            HttpServletRequest request) {

        SendTxResultDTO result = sendTxService.procesarTransaccion(recargaRequest.toSendTxRequest());
        int code = result.isExitoso() ? 1 : 0;
        return ResponseEntity.ok(ApiResponse.<SendTxResultDTO>builder()
                .code(code)
                .codigo(result.getCodigo())
                .message(result.getMensaje())
                .path(request.getRequestURI())
                .data(result)
                .build());
    }

    @Operation(summary = "Realizar pago de recibo de servicio")
    @PostMapping("/servicios")
    public ResponseEntity<ApiResponse<SendTxResultDTO>> pagarServicio(
            @Valid @RequestBody PagoServicioRequestDTO servicioRequest,
            HttpServletRequest request) {

        SendTxResultDTO result = sendTxService.procesarTransaccion(servicioRequest.toSendTxRequest());
        int code = result.isExitoso() ? 1 : 0;
        return ResponseEntity.ok(ApiResponse.<SendTxResultDTO>builder()
                .code(code)
                .codigo(result.getCodigo())
                .message(result.getMensaje())
                .path(request.getRequestURI())
                .data(result)
                .build());
    }

    @Operation(summary = "Realizar venta o pago de servicio (POST sendTx)")
    @PostMapping("/sendTx")
    public ResponseEntity<ApiResponse<SendTxResultDTO>> sendTx(
            @Valid @RequestBody SendTxRequestDTO sendTxRequest,
            HttpServletRequest request) {

        SendTxResultDTO result = sendTxService.procesarTransaccion(sendTxRequest);
        int code = result.isExitoso() ? 1 : 0;
        return ResponseEntity.ok(ApiResponse.<SendTxResultDTO>builder()
                .code(code)
                .codigo(result.getCodigo())
                .message(result.getMensaje())
                .path(request.getRequestURI())
                .data(result)
                .build());
    }

    @Operation(summary = "Obtener el logo oficial del servicio por ID")
    @GetMapping(value = "/servicios/{idServicio}/logo", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> getServiceLogo(@PathVariable("idServicio") Integer idServicio) {
        byte[] logoBytes = servicioLogoService.obtenerLogoPorServicio(idServicio);
        if (logoBytes == null || logoBytes.length == 0) {
            return ResponseEntity.notFound().build();
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_PNG);
        headers.setCacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic());
        return new ResponseEntity<>(logoBytes, headers, HttpStatus.OK);
    }

    @Operation(summary = "Sincronizar y almacenar en base de datos todos los logos del catálogo")
    @PostMapping("/servicios/logos/sincronizar")
    public ResponseEntity<ApiResponse<String>> sincronizarLogos(HttpServletRequest request) {
        servicioLogoService.sincronizarLogos();
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1)
                .message("Sincronización de logos iniciada con éxito")
                .path(request.getRequestURI())
                .data("OK")
                .build());
    }
}
