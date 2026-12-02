package cl.colliclothes.producto_microservicio.repository;

import cl.colliclothes.producto_microservicio.model.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    List<Producto> findByCategoriaId(Long categoriaId);

    List<Producto> findByOfertaTrue();

    boolean existsByCategoriaId(Long categoriaId);

    @Query("select p from Producto p where p.stock <= p.stockCritico")
    List<Producto> findStockCritico();

    /** Trae los productos bloqueándolos hasta terminar la transacción, para que dos compras simultáneas no vendan el mismo stock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id in :ids")
    List<Producto> findByIdInForUpdate(@Param("ids") Collection<Long> ids);
}
