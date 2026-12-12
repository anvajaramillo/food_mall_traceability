package com.food.mall.traceability.infrastructure.input.rest;

import com.food.mall.traceability.application.dto.request.TraceRequestDto;
import com.food.mall.traceability.application.dto.response.TraceResponseDto;
import com.food.mall.traceability.application.handler.ITraceHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/traces")
@AllArgsConstructor
@Tag(name = "Trazabilidad", description = "Historial de estados de los pedidos")
public class TraceRestController {

    private final ITraceHandler traceHandler;

    @Operation(summary = "Registrar cambio de estado",
            description = "Crea la trazabilidad del pedido si no existe, o la actualiza, y agrega el estado a su historial.")
    @ApiResponse(responseCode = "204", description = "Cambio de estado registrado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "503", description = "No se pudo guardar en DynamoDB")
    @PostMapping("")
    public ResponseEntity<Void> saveStatusChange(@Valid @RequestBody TraceRequestDto traceRequestDto) {
        traceHandler.saveStatusChange(traceRequestDto);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Consultar mis pedidos en un restaurante",
            description = "Devuelve el historial de estados de los pedidos del cliente autenticado en el restaurante, "
                    + "creados en las últimas 24 horas, del más reciente al más antiguo.")
    @ApiResponse(responseCode = "200", description = "Pedidos del cliente (lista vacía si no tiene)")
    @ApiResponse(responseCode = "400", description = "Id de restaurante inválido")
    @ApiResponse(responseCode = "403", description = "El usuario no es cliente")
    @ApiResponse(responseCode = "503", description = "No se pudo consultar DynamoDB")
    @PreAuthorize("hasRole('CLIENT')")
    @GetMapping("/restaurants/{restaurantId}")
    public ResponseEntity<List<TraceResponseDto>> getClientTraces(
            @PathVariable @Positive(message = "El id del restaurante debe ser mayor a 0") Long restaurantId) {
        return ResponseEntity.ok(traceHandler.getClientTraces(restaurantId));
    }
}
