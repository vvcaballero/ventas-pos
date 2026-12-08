package com.pos.ventas.controller;

import com.pos.ventas.dto.AsignarSucursalesRequestDTO;
import com.pos.ventas.dto.ResponseDTO;
import com.pos.ventas.entity.Sucursal;
import com.pos.ventas.service.SucursalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sucursales")
public class SucursalController {

    @Autowired
    private SucursalService sucursalService;

    private ResponseEntity<ResponseDTO> responder(ResponseDTO r) {
        return r.getBody() == null ? ResponseEntity.badRequest().body(r) : ResponseEntity.ok(r);
    }

    // Sucursales a las que puede entrar el usuario de la sesión
    @GetMapping("/mias")
    public ResponseEntity<ResponseDTO> mias() {
        return responder(sucursalService.misSucursales());
    }

    // Todas las sucursales (solo ADMIN)
    @GetMapping("/all")
    public ResponseEntity<ResponseDTO> listar() {
        return responder(sucursalService.listarTodas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResponseDTO> buscarPorId(@PathVariable Long id) {
        return responder(sucursalService.buscarPorId(id));
    }

    @PostMapping
    public ResponseEntity<ResponseDTO> insertar(@RequestBody Sucursal request) {
        return responder(sucursalService.insertar(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ResponseDTO> actualizar(@PathVariable Long id, @RequestBody Sucursal request) {
        return responder(sucursalService.actualizar(id, request));
    }

    // Borrado lógico (activa = false)
    @DeleteMapping("/{id}")
    public ResponseEntity<ResponseDTO> eliminarLogico(@PathVariable Long id) {
        return responder(sucursalService.eliminarLogico(id));
    }

    // Sucursales asignadas a un usuario (solo ADMIN)
    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<ResponseDTO> asignaciones(@PathVariable Long idUsuario) {
        return responder(sucursalService.obtenerAsignaciones(idUsuario));
    }

    // Reemplaza las sucursales asignadas a un usuario (solo ADMIN)
    @PutMapping("/usuario/{idUsuario}")
    public ResponseEntity<ResponseDTO> asignar(@PathVariable Long idUsuario,
                                               @RequestBody AsignarSucursalesRequestDTO request) {
        return responder(sucursalService.asignarSucursales(idUsuario, request));
    }
}
