package cl.colliclothes.boleta_microservicio.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "boleta")
@Getter
@Setter
@NoArgsConstructor
public class Boleta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String numero;

    private LocalDateTime fecha;

    @Column(nullable = false)
    private Long usuarioId;

    private String clienteNombre;
    private String clienteApellido;
    private String clienteCorreo;

    private String calle;
    private String depto;
    private String region;
    private String comuna;
    private String indicaciones;

    private int total;

    @Enumerated(EnumType.STRING)
    private EstadoBoleta estado;

    @OneToMany(mappedBy = "boleta", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<DetalleBoleta> detalles = new ArrayList<>();
}
