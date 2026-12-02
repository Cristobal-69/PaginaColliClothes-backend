package cl.colliclothes.producto_microservicio.service;

import cl.colliclothes.producto_microservicio.dto.ProductoRequest;
import cl.colliclothes.producto_microservicio.dto.ProductoResponse;
import cl.colliclothes.producto_microservicio.model.Categoria;
import cl.colliclothes.producto_microservicio.model.Producto;
import cl.colliclothes.producto_microservicio.repository.CategoriaRepository;
import cl.colliclothes.producto_microservicio.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Lógica de negocio del catálogo de productos. */
@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    @Transactional(readOnly = true)
    public List<ProductoResponse> listar(Long categoriaId) {
        List<Producto> productos = categoriaId == null
                ? productoRepository.findAll()
                : productoRepository.findByCategoriaId(categoriaId);
        return productos.stream().map(ProductoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> ofertas() {
        return productoRepository.findByOfertaTrue().stream().map(ProductoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> criticos() {
        return productoRepository.findStockCritico().stream().map(ProductoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long id) {
        return ProductoResponse.de(buscar(id));
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest datos) {
        Producto producto = new Producto();
        aplicar(producto, datos);
        return ProductoResponse.de(productoRepository.save(producto));
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest datos) {
        Producto producto = buscar(id);
        aplicar(producto, datos);
        return ProductoResponse.de(productoRepository.save(producto));
    }

    @Transactional
    public void eliminar(Long id) {
        productoRepository.delete(buscar(id));
    }

    private Producto buscar(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado."));
    }

    /** Valida las reglas de negocio y copia los datos al producto. */
    private void aplicar(Producto producto, ProductoRequest datos) {
        Categoria categoria = categoriaRepository.findById(datos.categoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La categoría indicada no existe."));

        if (datos.oferta() && (datos.precioOferta() <= 0 || datos.precioOferta() >= datos.precio())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El precio de oferta debe ser mayor a 0 y menor al precio normal.");
        }

        producto.setNombre(datos.nombre().trim());
        producto.setDescripcion(datos.descripcion());
        producto.setCategoria(categoria);
        producto.setPrecio(datos.precio());
        producto.setOferta(datos.oferta());
        // si no está en oferta, no se guarda un precio de oferta "huérfano"
        producto.setPrecioOferta(datos.oferta() ? datos.precioOferta() : 0);
        producto.setStock(datos.stock());
        producto.setStockCritico(datos.stockCritico());
        producto.setTalla(datos.talla());
        producto.setImg(datos.img());
    }
}
