
package com.pos.ventas.service;

import com.pos.ventas.dto.MovimientoRequestDTO;
import com.pos.ventas.dto.ResponseDTO;

import com.pos.ventas.entity.InventarioSucursal;
import com.pos.ventas.entity.MovimientoInventario;
import com.pos.ventas.entity.Producto;

import com.pos.ventas.repository.InventarioSucursalRepository;
import com.pos.ventas.repository.MovimientoInventarioRepository;
import com.pos.ventas.repository.ProductoRepository;

import com.pos.ventas.security.ContextoSesion;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.time.LocalDateTime;

@Service
public class InventarioServiceImpl implements InventarioService {

    @Autowired
    private MovimientoInventarioRepository movimientoRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private InventarioSucursalRepository inventarioSucursalRepository;

    // =============================================================
    // LISTAR MOVIMIENTOS DE LA SUCURSAL ACTIVA
    // =============================================================

    @Override
    public ResponseDTO listarMovimientos() {

        ResponseDTO response = new ResponseDTO();

        try {

            Long idSucursalActiva = ContextoSesion.idSucursal();

            if (idSucursalActiva == null) {
                throw new IllegalStateException(
                        "No hay una sucursal activa en la sesión");
            }

            response.setMensaje("OK");

            response.setBody(
                    movimientoRepository.findByIdSucursalOrderByFechaDesc(
                            idSucursalActiva
                    )
            );

        } catch (Exception e) {

            response.setMensaje(
                    "Error al listar movimientos: " + e.getMessage());

            response.setBody(null);
        }

        return response;
    }

    // =============================================================
    // LISTAR MOVIMIENTOS DE UN PRODUCTO EN LA SUCURSAL ACTIVA
    // =============================================================

    @Override
    public ResponseDTO listarPorProducto(Long idProducto) {

        ResponseDTO response = new ResponseDTO();

        try {

            Long idSucursalActiva = ContextoSesion.idSucursal();

            if (idSucursalActiva == null) {
                throw new IllegalStateException(
                        "No hay una sucursal activa en la sesión");
            }

            if (idProducto == null) {
                throw new IllegalArgumentException(
                        "El ID del producto es obligatorio");
            }

            response.setMensaje("OK");

            response.setBody(
                    movimientoRepository
                            .findByIdProductoAndIdSucursalOrderByFechaDesc(
                                    idProducto,
                                    idSucursalActiva
                            )
            );

        } catch (Exception e) {

            response.setMensaje(
                    "Error al listar movimientos del producto: "
                            + e.getMessage());

            response.setBody(null);
        }

        return response;
    }

    // =============================================================
    // REGISTRAR MOVIMIENTO DE INVENTARIO
    //
    // ENTRADA: suma stock (cantidad > 0)
    // SALIDA: resta stock (cantidad > 0)
    // AJUSTE: suma o resta (cantidad distinta de 0)
    //
    // El inventario se modifica en inventario_sucursal.
    // No se modifica productos.stock.
    // =============================================================

    @Override
    @Transactional
    public ResponseDTO registrarMovimiento(
            MovimientoRequestDTO request) {

        ResponseDTO response = new ResponseDTO();

        try {

            // =====================================================
            // 1. VALIDAR INFORMACIÓN RECIBIDA
            // =====================================================

            if (request == null
                    || request.getIdProducto() == null
                    || request.getCantidad() == null
                    || request.getTipoMovimiento() == null) {

                throw new IllegalArgumentException(
                        "Producto, tipo y cantidad son obligatorios");
            }

            // =====================================================
            // 2. OBTENER USUARIO Y SUCURSAL DE LA SESIÓN
            // =====================================================

            Long idSucursalActiva = ContextoSesion.idSucursal();

            Long idUsuarioSesion = ContextoSesion.idUsuario();

            if (idUsuarioSesion == null) {
                throw new IllegalStateException(
                        "No hay un usuario autenticado");
            }

            if (idSucursalActiva == null) {
                throw new IllegalStateException(
                        "No hay una sucursal activa en la sesión");
            }

            // =====================================================
            // 3. VALIDAR TIPO DE MOVIMIENTO
            // =====================================================

            String tipo = request.getTipoMovimiento()
                    .trim()
                    .toUpperCase();

            int cantidad = request.getCantidad();

            // =====================================================
            // 4. BUSCAR PRODUCTO
            // =====================================================

            Producto prod = productoRepository.findById(
                    request.getIdProducto()
            ).orElseThrow(() -> new IllegalArgumentException(
                    "Producto no encontrado con ID: "
                            + request.getIdProducto()));

            if (!Boolean.TRUE.equals(prod.getActivo())) {
                throw new IllegalArgumentException(
                        "El producto está inactivo: "
                                + prod.getNombre());
            }

            // =====================================================
            // 5. BUSCAR Y BLOQUEAR INVENTARIO DE LA SUCURSAL
            // =====================================================

            InventarioSucursal inventario =
                    inventarioSucursalRepository.findByIdForUpdate(
                            idSucursalActiva,
                            prod.getIdProducto()
                    ).orElseThrow(() -> new IllegalArgumentException(
                            "El producto '" + prod.getNombre()
                                    + "' no tiene inventario registrado "
                                    + "en la sucursal activa"));

            int stockActual = inventario.getStock() == null
                    ? 0
                    : inventario.getStock();

            int nuevoStock;

            // =====================================================
            // 6. CALCULAR NUEVO STOCK
            // =====================================================

            switch (tipo) {

                case "ENTRADA":

                    if (cantidad <= 0) {
                        throw new IllegalArgumentException(
                                "La cantidad de entrada debe ser mayor a 0");
                    }

                    nuevoStock = stockActual + cantidad;

                    break;

                case "SALIDA":

                    if (cantidad <= 0) {
                        throw new IllegalArgumentException(
                                "La cantidad de salida debe ser mayor a 0");
                    }

                    nuevoStock = stockActual - cantidad;

                    break;

                case "AJUSTE":

                    if (cantidad == 0) {
                        throw new IllegalArgumentException(
                                "El ajuste no puede ser 0");
                    }

                    nuevoStock = stockActual + cantidad;

                    break;

                default:

                    throw new IllegalArgumentException(
                            "Tipo inválido. Permitidos: "
                                    + "ENTRADA, SALIDA, AJUSTE");
            }

            // =====================================================
            // 7. VALIDAR QUE NO QUEDE STOCK NEGATIVO
            // =====================================================

            if (nuevoStock < 0) {
                throw new IllegalArgumentException(
                        "Stock insuficiente. Stock actual en esta "
                                + "sucursal: " + stockActual);
            }

            // =====================================================
            // 8. ACTUALIZAR INVENTARIO DE LA SUCURSAL
            // =====================================================

            inventario.setStock(nuevoStock);

            inventarioSucursalRepository.save(inventario);

            // =====================================================
            // 9. REGISTRAR MOVIMIENTO
            // =====================================================

            MovimientoInventario mov = new MovimientoInventario();

            mov.setIdProducto(prod.getIdProducto());

            mov.setTipo(tipo);

            mov.setCantidad(cantidad);

            mov.setMotivo(request.getMotivo());

            mov.setIdUsuario(idUsuarioSesion);

            mov.setIdSucursal(idSucursalActiva);

            mov.setFecha(LocalDateTime.now());

            MovimientoInventario movimientoGuardado =
                    movimientoRepository.save(mov);

            // =====================================================
            // 10. RESPUESTA
            // =====================================================

            response.setMensaje(
                    "Movimiento registrado correctamente. "
                            + "Stock anterior: " + stockActual
                            + ". Nuevo stock: " + nuevoStock
            );

            response.setBody(movimientoGuardado);

        } catch (Exception e) {

            TransactionAspectSupport.currentTransactionStatus()
                    .setRollbackOnly();

            response.setMensaje(
                    "Error al registrar movimiento: "
                            + e.getMessage());

            response.setBody(null);
        }

        return response;
    }
}
