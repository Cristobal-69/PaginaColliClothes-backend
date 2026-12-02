package cl.colliclothes.producto_microservicio.service;

import cl.colliclothes.producto_microservicio.dto.ItemPrecio;
import cl.colliclothes.producto_microservicio.dto.ItemStock;
import cl.colliclothes.producto_microservicio.model.Producto;
import cl.colliclothes.producto_microservicio.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private StockService stockService;

    private Producto producto(long id, String nombre, int precio, int precioOferta, int stock) {
        Producto p = new Producto();
        p.setId(id);
        p.setNombre(nombre);
        p.setPrecio(precio);
        p.setOferta(precioOferta > 0);
        p.setPrecioOferta(precioOferta);
        p.setStock(stock);
        return p;
    }

    // ---------- consultar ----------

    @Test
    void consultarUsaElPrecioDeOfertaCuandoLaHay() {
        Producto polera = producto(1L, "Polera", 12990, 9990, 25);
        Producto gorro = producto(2L, "Gorro", 6990, 0, 4);
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(polera, gorro));

        List<ItemPrecio> precios = stockService.consultar(List.of(new ItemStock(1L, 2), new ItemStock(2L, 1)));

        assertEquals(2, precios.size());
        assertEquals(new ItemPrecio(1L, "Polera", 9990, 2), precios.get(0));
        assertEquals(new ItemPrecio(2L, "Gorro", 6990, 1), precios.get(1));
        assertEquals(25, polera.getStock()); // consultar no toca el stock
    }

    @Test
    void consultarProductoInexistenteDevuelve404() {
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> stockService.consultar(List.of(new ItemStock(9L, 1))));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    // ---------- descontar ----------

    @Test
    void descontarRestaElStockYDevuelveLosPrecios() {
        Producto polera = producto(1L, "Polera", 10000, 0, 10);
        Producto gorro = producto(2L, "Gorro", 6990, 0, 4);
        when(productoRepository.findByIdInForUpdate(anyCollection())).thenReturn(List.of(polera, gorro));

        List<ItemPrecio> precios = stockService.descontar(List.of(new ItemStock(1L, 3), new ItemStock(2L, 1)));

        assertEquals(7, polera.getStock());
        assertEquals(3, gorro.getStock());
        assertEquals(new ItemPrecio(1L, "Polera", 10000, 3), precios.get(0));
        assertEquals(new ItemPrecio(2L, "Gorro", 6990, 1), precios.get(1));
        verify(productoRepository).saveAll(any());
    }

    @Test
    void descontarPuedeDejarElStockEnCero() {
        Producto gorro = producto(2L, "Gorro", 6990, 0, 4);
        when(productoRepository.findByIdInForUpdate(anyCollection())).thenReturn(List.of(gorro));

        stockService.descontar(List.of(new ItemStock(2L, 4)));

        assertEquals(0, gorro.getStock());
    }

    @Test
    void descontarConStockInsuficienteDevuelve409YNoModificaNingunProducto() {
        Producto polera = producto(1L, "Polera", 10000, 0, 10);
        Producto gorro = producto(2L, "Gorro", 6990, 0, 4);
        when(productoRepository.findByIdInForUpdate(anyCollection())).thenReturn(List.of(polera, gorro));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> stockService.descontar(List.of(new ItemStock(1L, 3), new ItemStock(2L, 5))));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Gorro"));
        assertEquals(10, polera.getStock()); // el primero tampoco se descontó
        assertEquals(4, gorro.getStock());
        verify(productoRepository, never()).saveAll(any());
    }

    @Test
    void descontarSumaLosItemsRepetidosAntesDeValidarElStock() {
        Producto polera = producto(1L, "Polera", 10000, 0, 5);
        when(productoRepository.findByIdInForUpdate(anyCollection())).thenReturn(List.of(polera));

        // 3 + 3 = 6 > 5: partir el pedido en dos ítems no debe saltarse el control
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> stockService.descontar(List.of(new ItemStock(1L, 3), new ItemStock(1L, 3))));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals(5, polera.getStock());
    }

    @Test
    void descontarItemsRepetidosConStockSuficienteLosJunta() {
        Producto polera = producto(1L, "Polera", 10000, 0, 10);
        when(productoRepository.findByIdInForUpdate(anyCollection())).thenReturn(List.of(polera));

        List<ItemPrecio> precios = stockService.descontar(List.of(new ItemStock(1L, 3), new ItemStock(1L, 3)));

        assertEquals(1, precios.size());
        assertEquals(6, precios.get(0).cantidad());
        assertEquals(4, polera.getStock());
    }

    @Test
    void descontarProductoInexistenteDevuelve404() {
        when(productoRepository.findByIdInForUpdate(anyCollection())).thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> stockService.descontar(List.of(new ItemStock(9L, 1))));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(productoRepository, never()).saveAll(any());
    }

    @Test
    void listaVaciaDevuelve400() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> stockService.descontar(List.of()));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void cantidadMenorA1Devuelve400() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> stockService.descontar(List.of(new ItemStock(1L, 0))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void itemSinProductoIdDevuelve400() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> stockService.consultar(List.of(new ItemStock(null, 1))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    // ---------- reponer ----------

    @Test
    void reponerSumaElStockDevuelto() {
        Producto polera = producto(1L, "Polera", 10000, 0, 7);
        when(productoRepository.findByIdInForUpdate(anyCollection())).thenReturn(List.of(polera));

        stockService.reponer(List.of(new ItemStock(1L, 3)));

        assertEquals(10, polera.getStock());
        verify(productoRepository).saveAll(any());
    }

    @Test
    void reponerIgnoraProductosQueYaNoExisten() {
        when(productoRepository.findByIdInForUpdate(anyCollection())).thenReturn(List.of());

        assertDoesNotThrow(() -> stockService.reponer(List.of(new ItemStock(9L, 2))));
    }
}
