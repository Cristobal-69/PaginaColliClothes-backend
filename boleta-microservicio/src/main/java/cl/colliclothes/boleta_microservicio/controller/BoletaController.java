package cl.colliclothes.boleta_microservicio.controller;

import cl.colliclothes.boleta_microservicio.dto.BoletaRequest;
import cl.colliclothes.boleta_microservicio.model.Boleta;
import cl.colliclothes.boleta_microservicio.security.AuthUser;
import cl.colliclothes.boleta_microservicio.service.BoletaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/boletas")
@RequiredArgsConstructor
@Tag(name = "Boletas", description = "Compras y órdenes")
public class BoletaController {

    private final BoletaService boletaService;

    @Operation(summary = "Lista todas las boletas (ADMIN y VENDEDOR)")
    @GetMapping
    public List<Boleta> listar() {
        return boletaService.listar();
    }

    @Operation(summary = "Boletas del usuario autenticado")
    @GetMapping("/mis-boletas")
    public List<Boleta> mias(@AuthenticationPrincipal AuthUser usuario) {
        return boletaService.listarDeUsuario(usuario.id());
    }

    @Operation(summary = "Detalle de una boleta; un cliente solo puede ver las suyas")
    @GetMapping("/{id}")
    public Boleta obtener(@PathVariable Long id, @AuthenticationPrincipal AuthUser usuario) {
        Boleta boleta = boletaService.obtener(id);
        boolean esCliente = "CLIENTE".equals(usuario.rol());
        boolean esSuya = boleta.getUsuarioId().equals(usuario.id());
        if (esCliente && !esSuya) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes ver esta boleta.");
        }
        return boleta;
    }

    @Operation(summary = "Genera una boleta con su detalle y descuenta el stock en producto-service")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Boleta crear(@Valid @RequestBody BoletaRequest req, @AuthenticationPrincipal AuthUser usuario) {
        return boletaService.crear(req, usuario);
    }
}
