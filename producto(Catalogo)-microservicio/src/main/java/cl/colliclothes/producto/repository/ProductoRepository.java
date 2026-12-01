package cl.colliclothes.producto.repository;

import cl.colliclothes.producto.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    List<Producto> findByCategoriaId(Long categoriaId);

    List<Producto> findByOfertaTrue();

    boolean existsByCategoriaId(Long categoriaId);

    @Query("select p from Producto p where p.stock <= p.stockCritico")
    List<Producto> findStockCritico();
}
