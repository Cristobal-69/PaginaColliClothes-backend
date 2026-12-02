package cl.colliclothes.producto_microservicio.service;

import cl.colliclothes.producto_microservicio.dto.ItemPrecio;
import cl.colliclothes.producto_microservicio.dto.ItemStock;
import cl.colliclothes.producto_microservicio.model.Producto;
import cl.colliclothes.producto_microservicio.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Operaciones de stock que usa boleta-service al generar una compra. Todo o nada: si algo falla no se modifica nada. */
@Service
@RequiredArgsConstructor
public class StockService {

    private final ProductoRepository productoRepository;

    /** Precios vigentes de los ítems, sin tocar el stock (pago fallido). */
    @Transactional(readOnly = true)
    public List<ItemPrecio> consultar(List<ItemStock> items) {
        Map<Long, Integer> pedido = agrupar(items);
        Map<Long, Producto> productos = indexar(productoRepository.findAllById(pedido.keySet()));
        return armarPrecios(pedido, productos);
    }

    /** Descuenta el stock de todos los ítems o de ninguno, y devuelve los precios cobrados. */
    @Transactional
    public List<ItemPrecio> descontar(List<ItemStock> items) {
        Map<Long, Integer> pedido = agrupar(items);
        Map<Long, Producto> productos = indexar(productoRepository.findByIdInForUpdate(pedido.keySet()));
        List<ItemPrecio> precios = armarPrecios(pedido, productos);

        // primero se valida todo; recién después se descuenta
        pedido.forEach((id, cantidad) -> {
            Producto p = productos.get(id);
            if (p.getStock() < cantidad) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Stock insuficiente para " + p.getNombre() + ". Disponible: " + p.getStock() + ".");
            }
        });
        pedido.forEach((id, cantidad) -> {
            Producto p = productos.get(id);
            p.setStock(p.getStock() - cantidad);
        });
        productoRepository.saveAll(productos.values());
        return precios;
    }

    /** Devuelve el stock (compensación si boleta no pudo guardar la compra). Ignora productos que ya no existen. */
    @Transactional
    public void reponer(List<ItemStock> items) {
        Map<Long, Integer> pedido = agrupar(items);
        List<Producto> productos = productoRepository.findByIdInForUpdate(pedido.keySet());
        productos.forEach(p -> p.setStock(p.getStock() + pedido.get(p.getId())));
        productoRepository.saveAll(productos);
    }

    /** Valida la lista y junta los ítems repetidos del mismo producto, para que no se salten el control de stock. */
    private Map<Long, Integer> agrupar(List<ItemStock> items) {
        if (items == null || items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes indicar al menos un producto.");
        }
        Map<Long, Integer> pedido = new LinkedHashMap<>();
        for (ItemStock item : items) {
            if (item == null || item.productoId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cada ítem debe indicar el producto.");
            }
            if (item.cantidad() < 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad debe ser al menos 1.");
            }
            pedido.merge(item.productoId(), item.cantidad(), Integer::sum);
        }
        return pedido;
    }

    private Map<Long, Producto> indexar(List<Producto> productos) {
        return productos.stream().collect(Collectors.toMap(Producto::getId, Function.identity()));
    }

    private List<ItemPrecio> armarPrecios(Map<Long, Integer> pedido, Map<Long, Producto> productos) {
        return pedido.entrySet().stream().map(e -> {
            Producto p = productos.get(e.getKey());
            if (p == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto " + e.getKey() + " no encontrado.");
            }
            int precio = p.isOferta() && p.getPrecioOferta() > 0 ? p.getPrecioOferta() : p.getPrecio();
            return new ItemPrecio(p.getId(), p.getNombre(), precio, e.getValue());
        }).toList();
    }
}
