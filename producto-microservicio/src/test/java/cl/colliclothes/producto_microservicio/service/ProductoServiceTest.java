package cl.colliclothes.producto_microservicio.service;

import cl.colliclothes.producto_microservicio.dto.ProductoRequest;
import cl.colliclothes.producto_microservicio.dto.ProductoResponse;
import cl.colliclothes.producto_microservicio.model.Categoria;
import cl.colliclothes.producto_microservicio.model.Producto;
import cl.colliclothes.producto_microservicio.repository.CategoriaRepository;
import cl.colliclothes.producto_microservicio.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private ProductoService productoService;

    private Categoria categoria(long id, String nombre) {
        Categoria c = new Categoria();
        c.setId(id);
        c.setNombre(nombre);
        return c;
    }

    private Producto producto(long id, Categoria categoria) {
        Producto p = new Producto();
        p.setId(id);
        p.setNombre("Producto " + id);
        p.setCategoria(categoria);
        p.setPrecio(10000);
        p.setStock(10);
        p.setStockCritico(5);
        return p;
    }

    private ProductoRequest request(long categoriaId, int precio, boolean oferta, int precioOferta) {
        return new ProductoRequest("  Polera Test  ", "desc", categoriaId, precio, oferta, precioOferta,
                10, 5, "M", "/img/x.jpg");
    }

    @Test
    void crearGuardaElProductoConSuCategoria() {
        Categoria poleras = categoria(1L, "Poleras");
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(poleras));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> {
            Producto p = inv.getArgument(0);
            p.setId(99L);
            return p;
        });

        ProductoResponse r = productoService.crear(request(1L, 10000, false, 0));

        assertEquals(99L, r.id());
        assertEquals("Polera Test", r.nombre());
        assertEquals(1L, r.categoriaId());
        assertEquals("Poleras", r.categoriaNombre());
    }

    @Test
    void crearConCategoriaInexistenteDevuelve400() {
        when(categoriaRepository.findById(7L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> productoService.crear(request(7L, 10000, false, 0)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(productoRepository, never()).save(any());
    }

    @Test
    void ofertaConPrecioMayorOIgualAlNormalDevuelve400() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria(1L, "Poleras")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> productoService.crear(request(1L, 10000, true, 10000)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(productoRepository, never()).save(any());
    }

    @Test
    void ofertaSinPrecioDeOfertaDevuelve400() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria(1L, "Poleras")));

        assertThrows(ResponseStatusException.class,
                () -> productoService.crear(request(1L, 10000, true, 0)));
    }

    @Test
    void ofertaValidaSeGuardaConSuPrecio() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria(1L, "Poleras")));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponse r = productoService.crear(request(1L, 10000, true, 7990));

        assertTrue(r.oferta());
        assertEquals(7990, r.precioOferta());
    }

    @Test
    void sinOfertaSeLimpiaElPrecioDeOferta() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria(1L, "Poleras")));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponse r = productoService.crear(request(1L, 10000, false, 5000));

        assertFalse(r.oferta());
        assertEquals(0, r.precioOferta());
    }

    @Test
    void obtenerInexistenteDevuelve404() {
        when(productoRepository.findById(5L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> productoService.obtener(5L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void actualizarModificaLosDatosDelProductoExistente() {
        Categoria poleras = categoria(1L, "Poleras");
        Categoria polerones = categoria(2L, "Polerones");
        Producto existente = producto(3L, poleras);
        when(productoRepository.findById(3L)).thenReturn(Optional.of(existente));
        when(categoriaRepository.findById(2L)).thenReturn(Optional.of(polerones));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponse r = productoService.actualizar(3L, request(2L, 20000, false, 0));

        assertEquals(3L, r.id());
        assertEquals(2L, r.categoriaId());
        assertEquals(20000, r.precio());
    }

    @Test
    void actualizarInexistenteDevuelve404() {
        when(productoRepository.findById(3L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> productoService.actualizar(3L, request(1L, 10000, false, 0)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void eliminarBorraElProducto() {
        Producto existente = producto(3L, categoria(1L, "Poleras"));
        when(productoRepository.findById(3L)).thenReturn(Optional.of(existente));

        productoService.eliminar(3L);

        verify(productoRepository).delete(existente);
    }

    @Test
    void eliminarInexistenteDevuelve404YNoBorra() {
        when(productoRepository.findById(3L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> productoService.eliminar(3L));
        verify(productoRepository, never()).delete(any());
    }

    @Test
    void listarSinFiltroTraeTodos() {
        Categoria c = categoria(1L, "Poleras");
        when(productoRepository.findAll()).thenReturn(List.of(producto(1L, c), producto(2L, c)));

        assertEquals(2, productoService.listar(null).size());
        verify(productoRepository, never()).findByCategoriaId(any());
    }

    @Test
    void listarConCategoriaFiltra() {
        Categoria c = categoria(1L, "Poleras");
        when(productoRepository.findByCategoriaId(1L)).thenReturn(List.of(producto(1L, c)));

        assertEquals(1, productoService.listar(1L).size());
        verify(productoRepository, never()).findAll();
    }

    @Test
    void criticosDevuelveLosDelRepositorio() {
        Categoria c = categoria(1L, "Poleras");
        when(productoRepository.findStockCritico()).thenReturn(List.of(producto(4L, c)));

        List<ProductoResponse> criticos = productoService.criticos();

        assertEquals(1, criticos.size());
        assertEquals(4L, criticos.get(0).id());
    }
}
