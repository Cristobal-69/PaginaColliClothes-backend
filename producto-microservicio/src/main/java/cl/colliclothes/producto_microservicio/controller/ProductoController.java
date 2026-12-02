package cl.colliclothes.producto_microservicio.controller;

import cl.colliclothes.producto_microservicio.dto.ProductoRequest;
import cl.colliclothes.producto_microservicio.dto.ProductoResponse;
import cl.colliclothes.producto_microservicio.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/productos")
@RequiredArgsConstructor
@Tag(name = "Productos")
public class ProductoController {

    private final ProductoService productoService;

    @Operation(summary = "Lista productos, con filtro opcional por categoría (público)")
    @ApiResponse(responseCode = "200", description = "Listado de productos")
    @GetMapping
    public List<ProductoResponse> listar(@RequestParam(required = false) Long categoriaId) {
        return productoService.listar(categoriaId);
    }

    @Operation(summary = "Lista los productos en oferta (público)")
    @GetMapping("/ofertas")
    public List<ProductoResponse> ofertas() {
        return productoService.ofertas();
    }

    @Operation(summary = "Productos con stock igual o bajo el crítico (ADMIN)")
    @ApiResponse(responseCode = "401", description = "Sin token o token inválido")
    @ApiResponse(responseCode = "403", description = "El rol no tiene permiso")
    @GetMapping("/criticos")
    public List<ProductoResponse> criticos() {
        return productoService.criticos();
    }

    @Operation(summary = "Detalle de un producto (público)")
    @ApiResponse(responseCode = "200", description = "Producto encontrado")
    @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    @GetMapping("/{id}")
    public ProductoResponse obtener(@PathVariable Long id) {
        return productoService.obtener(id);
    }

    @Operation(summary = "Crea un producto (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Producto creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "401", description = "Sin token o token inválido")
    @ApiResponse(responseCode = "403", description = "El rol no tiene permiso")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductoResponse crear(@Valid @RequestBody ProductoRequest producto) {
        return productoService.crear(producto);
    }

    @Operation(summary = "Actualiza un producto (ADMIN)")
    @ApiResponse(responseCode = "200", description = "Producto actualizado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    @PutMapping("/{id}")
    public ProductoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest producto) {
        return productoService.actualizar(id, producto);
    }

    @Operation(summary = "Elimina un producto (ADMIN)")
    @ApiResponse(responseCode = "204", description = "Producto eliminado")
    @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        productoService.eliminar(id);
    }
}
