package cl.colliclothes.producto_microservicio.service;

import cl.colliclothes.producto_microservicio.dto.CategoriaRequest;
import cl.colliclothes.producto_microservicio.dto.CategoriaResponse;
import cl.colliclothes.producto_microservicio.model.Categoria;
import cl.colliclothes.producto_microservicio.repository.CategoriaRepository;
import cl.colliclothes.producto_microservicio.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        return categoriaRepository.findAll().stream().map(CategoriaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse obtener(Long id) {
        return CategoriaResponse.de(buscar(id));
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest datos) {
        if (categoriaRepository.existsByNombreIgnoreCase(datos.nombre().trim())) {
            throw nombreDuplicado();
        }
        return guardar(new Categoria(), datos);
    }

    @Transactional
    public CategoriaResponse actualizar(Long id, CategoriaRequest datos) {
        Categoria categoria = buscar(id);
        if (categoriaRepository.existsByNombreIgnoreCaseAndIdNot(datos.nombre().trim(), id)) {
            throw nombreDuplicado();
        }
        return guardar(categoria, datos);
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = buscar(id);
        if (productoRepository.existsByCategoriaId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La categoría tiene productos asociados.");
        }
        categoriaRepository.delete(categoria);
    }

    private Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada."));
    }

    private CategoriaResponse guardar(Categoria categoria, CategoriaRequest datos) {
        categoria.setNombre(datos.nombre().trim());
        categoria.setDescripcion(datos.descripcion());
        categoria.setImg(datos.img());
        try {
            return CategoriaResponse.de(categoriaRepository.saveAndFlush(categoria));
        } catch (DataIntegrityViolationException e) {
            throw nombreDuplicado();
        }
    }

    private ResponseStatusException nombreDuplicado() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre.");
    }
}
