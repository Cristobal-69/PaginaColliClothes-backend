package cl.colliclothes.producto_microservicio.controller;

import cl.colliclothes.producto_microservicio.dto.ItemPrecio;
import cl.colliclothes.producto_microservicio.dto.ItemStock;
import cl.colliclothes.producto_microservicio.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Solo para otros microservicios (boleta-service). Exige el header X-Internal-Key; no sirve el token de un usuario. */
@RestController
@RequestMapping("/internal/stock")
@RequiredArgsConstructor
@Tag(name = "Stock (interno)", description = "Uso exclusivo de boleta-service, con el header X-Internal-Key")
public class InternalStockController {

    private final StockService stockService;

    @Operation(summary = "Precios vigentes de los ítems, sin tocar el stock")
    @ApiResponse(responseCode = "200", description = "Precios de cada ítem")
    @ApiResponse(responseCode = "401", description = "Falta X-Internal-Key o es incorrecta")
    @ApiResponse(responseCode = "404", description = "Algún producto no existe")
    @PostMapping("/consultar")
    public List<ItemPrecio> consultar(@RequestBody List<ItemStock> items) {
        return stockService.consultar(items);
    }

    @Operation(summary = "Descuenta el stock de todos los ítems (o de ninguno) y devuelve los precios")
    @ApiResponse(responseCode = "200", description = "Stock descontado")
    @ApiResponse(responseCode = "400", description = "Lista vacía o cantidades inválidas")
    @ApiResponse(responseCode = "404", description = "Algún producto no existe")
    @ApiResponse(responseCode = "409", description = "Stock insuficiente")
    @PostMapping("/descontar")
    public List<ItemPrecio> descontar(@RequestBody List<ItemStock> items) {
        return stockService.descontar(items);
    }

    @Operation(summary = "Devuelve stock (compensación cuando la boleta no se pudo guardar)")
    @ApiResponse(responseCode = "204", description = "Stock repuesto")
    @PostMapping("/reponer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reponer(@RequestBody List<ItemStock> items) {
        stockService.reponer(items);
    }
}
