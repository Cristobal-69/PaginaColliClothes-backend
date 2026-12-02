package cl.colliclothes.producto_microservicio.service;

import cl.colliclothes.producto_microservicio.dto.CategoriaRequest;
import cl.colliclothes.producto_microservicio.model.Categoria;
import cl.colliclothes.producto_microservicio.repository.CategoriaRepository;
import cl.colliclothes.producto_microservicio.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @Test
    void crearConNombreDuplicadoDevuelve409() {
        when(categoriaRepository.existsByNombreIgnoreCase("Poleras")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> categoriaService.crear(new CategoriaRequest("Poleras", null, null)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(categoriaRepository, never()).saveAndFlush(any());
    }

    @Test
    void eliminarConProductosAsociadosDevuelve409() {
        Categoria c = new Categoria();
        c.setId(1L);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(c));
        when(productoRepository.existsByCategoriaId(1L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> categoriaService.eliminar(1L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(categoriaRepository, never()).delete(any());
    }

    @Test
    void eliminarSinProductosBorra() {
        Categoria c = new Categoria();
        c.setId(1L);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(c));
        when(productoRepository.existsByCategoriaId(1L)).thenReturn(false);

        categoriaService.eliminar(1L);

        verify(categoriaRepository).delete(c);
    }

    @Test
    void obtenerInexistenteDevuelve404() {
        when(categoriaRepository.findById(9L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> categoriaService.obtener(9L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
