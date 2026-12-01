package cl.colliclothes.boleta_microservicio.service;

import cl.colliclothes.boleta_microservicio.client.ProductoClient;
import cl.colliclothes.boleta_microservicio.dto.BoletaRequest;
import cl.colliclothes.boleta_microservicio.dto.ItemPrecio;
import cl.colliclothes.boleta_microservicio.dto.ItemStock;
import cl.colliclothes.boleta_microservicio.model.Boleta;
import cl.colliclothes.boleta_microservicio.model.DetalleBoleta;
import cl.colliclothes.boleta_microservicio.model.EstadoBoleta;
import cl.colliclothes.boleta_microservicio.repository.BoletaRepository;
import cl.colliclothes.boleta_microservicio.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BoletaService {

    private static final int NUMERO_BASE = 20260000;

    private final BoletaRepository boletaRepository;
    private final ProductoClient productoClient;

    public List<Boleta> listar() {
        return boletaRepository.findAllByOrderByFechaDesc();
    }

    public List<Boleta> listarDeUsuario(Long usuarioId) {
        return boletaRepository.findByUsuarioIdOrderByFechaDesc(usuarioId);
    }

    public Boleta obtener(Long id) {
        return boletaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Boleta no encontrada."));
    }

    
    public Boleta crear(BoletaRequest req, AuthUser usuario) {
        List<ItemStock> items = req.items().stream()
                .map(i -> new ItemStock(i.productoId(), i.cantidad()))
                .toList();

        List<ItemPrecio> precios = req.pagoExitoso()
                ? productoClient.descontarStock(items)
                : productoClient.consultar(items);

        Boleta boleta = new Boleta();
        boleta.setUsuarioId(usuario.id());
        boleta.setFecha(LocalDateTime.now());
        boleta.setEstado(req.pagoExitoso() ? EstadoBoleta.PAGADA : EstadoBoleta.FALLIDA);
        boleta.setClienteNombre(req.clienteNombre());
        boleta.setClienteApellido(req.clienteApellido());
        boleta.setClienteCorreo(req.clienteCorreo());
        boleta.setCalle(req.calle());
        boleta.setDepto(req.depto());
        boleta.setRegion(req.region());
        boleta.setComuna(req.comuna());
        boleta.setIndicaciones(req.indicaciones());

        int total = 0;
        for (ItemPrecio precio : precios) {
            DetalleBoleta detalle = new DetalleBoleta();
            detalle.setBoleta(boleta);
            detalle.setProductoId(precio.productoId());
            detalle.setProductoNombre(precio.nombre());
            detalle.setCantidad(precio.cantidad());
            detalle.setPrecioUnitario(precio.precioUnitario());
            detalle.setSubtotal(precio.precioUnitario() * precio.cantidad());
            boleta.getDetalles().add(detalle);
            total += detalle.getSubtotal();
        }
        boleta.setTotal(total);

        try {
            boleta.setNumero("#" + (NUMERO_BASE + boletaRepository.count() + 1));
            return boletaRepository.save(boleta);
        } catch (RuntimeException e) {
            if (req.pagoExitoso()) {
                productoClient.reponerStock(items);
            }
            throw e;
        }
    }
}
