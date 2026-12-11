package com.food.mall.traceability.infrastructure.input.rest;

import com.food.mall.traceability.application.dto.request.TraceRequestDto;
import com.food.mall.traceability.application.handler.ITraceHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}