package cl.colliclothes.producto_microservicio.config;

import cl.colliclothes.producto_microservicio.model.Categoria;
import cl.colliclothes.producto_microservicio.model.Producto;
import cl.colliclothes.producto_microservicio.repository.CategoriaRepository;
import cl.colliclothes.producto_microservicio.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Carga datos de prueba la primera vez que arranca con la BD vacía. */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    @Override
    public void run(String... args) {
        if (categoriaRepository.count() > 0) {
            return;
        }
        Categoria poleras = categoria("Poleras", "Algodón suave para todos los días.", "/img/poleras.svg");
        Categoria polerones = categoria("Polerones", "Abrigo cómodo con estilo urbano.", "/img/polerones.svg");
        Categoria pantalones = categoria("Pantalones", "Jeans, cargo y joggers para cada ocasión.", "/img/pantalones.svg");
        Categoria accesorios = categoria("Accesorios", "Gorros, mochilas y detalles que completan tu look.", "/img/accesorios.svg");

        producto("Polera Básica Algodón", "Corte regular, 100% algodón.", poleras, 9990, 0, 40, "S, M, L, XL", "/img/productos/polera-basica-algodon.jpg");
        producto("Polera Oversize Colli", "Corte holgado con logo bordado.", poleras, 12990, 9990, 25, "M, L, XL", "/img/productos/polera-oversize-colli.jpg");
        producto("Polerón Canguro Colli", "Polerón con capucha y bolsillo canguro.", polerones, 24990, 0, 18, "S, M, L", "/img/productos/poleron-canguro-colli.jpg");
        producto("Jeans Slim Azul", "Corte slim, denim elasticado.", pantalones, 29990, 0, 12, "28, 30, 32, 34", "/img/productos/jeans-slim-azul.jpg");
        producto("Gorro Beanie Colli", "Gorro de lana con logo.", accesorios, 6990, 0, 4, "Única", "/img/productos/gorro-beanie-colli.jpg");
    }

    private Categoria categoria(String nombre, String descripcion, String img) {
        Categoria c = new Categoria();
        c.setNombre(nombre);
        c.setDescripcion(descripcion);
        c.setImg(img);
        return categoriaRepository.save(c);
    }

    private void producto(String nombre, String descripcion, Categoria categoria, int precio, int precioOferta,
                          int stock, String talla, String img) {
        Producto p = new Producto();
        p.setNombre(nombre);
        p.setDescripcion(descripcion);
        p.setCategoria(categoria);
        p.setPrecio(precio);
        p.setOferta(precioOferta > 0);
        p.setPrecioOferta(precioOferta);
        p.setStock(stock);
        p.setStockCritico(5);
        p.setTalla(talla);
        p.setImg(img);
        productoRepository.save(p);
    }
}
