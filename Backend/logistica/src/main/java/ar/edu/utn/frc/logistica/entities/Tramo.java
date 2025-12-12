package ar.edu.utn.frc.logistica.entities;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tramo")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tramo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // FK a Ruta
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ruta", nullable = false)
    private Ruta ruta;

    // FK a Camion (opcional)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_camion")
    private Camion camion;

    @Column(name = "origen_lat", nullable = false)
    private Double origenLat;

    @Column(name = "origen_long", nullable = false)
    private Double origenLong;

    @Column(name = "destino_lat", nullable = false)
    private Double destinoLat;

    @Column(name = "destino_long", nullable = false)
    private Double destinoLong;

    @Column(nullable = false)
    private String tipo; // origen-deposito, deposito-deposito, deposito-destino, origen-destino...

    @Column(nullable = false)
    private String estado; // estimado, asignado, iniciado, finalizado

    @Column(name = "costo_aproximado")
    private Double costoAproximado;

    @Column(name = "costo_real")
    private Double costoReal;

    @Column(name = "fecha_hora_inicio")
    private String fechaHoraInicio;

    @Column(name = "fecha_hora_fin")
    private String fechaHoraFin;

    // Tracking de estadía en depósito (tiempo muerto)
    @Column(name = "fecha_hora_llegada_deposito")
    private String fechaHoraLlegadaDeposito;

    // Referencias a depósitos (opcional)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_deposito_origen")
    private Deposito depositoOrigen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_deposito_destino")
    private Deposito depositoDestino;
}

