package cl.colliclothes.producto_microservicio.controller;

import cl.colliclothes.producto_microservicio.dto.CategoriaRequest;
import cl.colliclothes.producto_microservicio.dto.CategoriaResponse;
import cl.colliclothes.producto_microservicio.service.CategoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categorias")
@RequiredArgsConstructor
@Tag(name = "Categorías")
public class CategoriaController {

    private final CategoriaService categoriaService;

    @Operation(summary = "Lista todas las categorías (público)")
    @GetMapping
    public List<CategoriaResponse> listar() {
        return categoriaService.listar();
    }

    @Operation(summary = "Detalle de una categoría (público)")
    @ApiResponse(responseCode = "404", description = "Categoría no encontrada")
    @GetMapping("/{id}")
    public CategoriaResponse obtener(@PathVariable Long id) {
        return categoriaService.obtener(id);
    }

    @Operation(summary = "Crea una categoría (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Categoría creada")
    @ApiResponse(responseCode = "409", description = "Nombre duplicado")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse crear(@Valid @RequestBody CategoriaRequest categoria) {
        return categoriaService.crear(categoria);
    }

    @Operation(summary = "Actualiza una categoría (ADMIN)")
    @PutMapping("/{id}")
    public CategoriaResponse actualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest categoria) {
        return categoriaService.actualizar(id, categoria);
    }

    @Operation(summary = "Elimina una categoría sin productos (ADMIN)")
    @ApiResponse(responseCode = "409", description = "La categoría tiene productos asociados")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        categoriaService.eliminar(id);
    }
}
