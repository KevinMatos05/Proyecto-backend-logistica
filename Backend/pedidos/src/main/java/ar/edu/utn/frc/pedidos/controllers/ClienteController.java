package ar.edu.utn.frc.pedidos.controllers;

import ar.edu.utn.frc.pedidos.dtos.ClienteResponseDTO;
import ar.edu.utn.frc.pedidos.dtos.CrearClienteDTO;
import ar.edu.utn.frc.pedidos.entities.Cliente;
import ar.edu.utn.frc.pedidos.mappers.EntityMapper;
import ar.edu.utn.frc.pedidos.services.ClienteService;
import ar.edu.utn.frc.pedidos.services.ServiceException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteService service;

    @GetMapping
    public ResponseEntity<List<ClienteResponseDTO>> getAll() {
        List<ClienteResponseDTO> clientes = service.getAll()
            .stream()
            .map(EntityMapper::toClienteDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(clientes);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        try {
            Cliente cliente = service.getById(id);
            return ResponseEntity.ok(EntityMapper.toClienteDTO(cliente));
        } catch (ServiceException e) {
            return ResponseEntity.notFound().header("Error-Message", e.getMessage()).build();
        }
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody CrearClienteDTO dto) {
        try {
            Cliente cliente = EntityMapper.toCliente(dto);
            Cliente created = service.create(cliente, dto.getPassword());
            return ResponseEntity.ok(EntityMapper.toClienteDTO(created));
        } catch (ServiceException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // Busqueda por DNI
    @GetMapping("/dni/{dni}")
    public ResponseEntity<?> getByDni(@PathVariable String dni) {
        try {
            Cliente cliente = service.getByDni(dni);
            return ResponseEntity.ok(EntityMapper.toClienteDTO(cliente));
        } catch (ServiceException e) {
            return ResponseEntity.notFound().header("Error-Message", e.getMessage()).build();
        }
    }
}

