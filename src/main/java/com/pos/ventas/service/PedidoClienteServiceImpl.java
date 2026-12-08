
package com.pos.ventas.service;

import com.pos.ventas.dto.*;
import com.pos.ventas.entity.DetallePedidoCliente;
import com.pos.ventas.entity.InventarioSucursal;
import com.pos.ventas.entity.MovimientoInventario;
import com.pos.ventas.entity.PedidoCliente;
import com.pos.ventas.entity.Producto;
import com.pos.ventas.entity.Sucursal;

import com.pos.ventas.repository.DetallePedidoClienteRepository;
import com.pos.ventas.repository.InventarioSucursalRepository;
import com.pos.ventas.repository.MovimientoInventarioRepository;
import com.pos.ventas.repository.PedidoClienteRepository;
import com.pos.ventas.repository.ProductoRepository;
import com.pos.ventas.repository.SucursalRepository;

import com.pos.ventas.security.ContextoSesion;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
public class PedidoClienteServiceImpl implements PedidoClienteService {

    @Autowired
    private PedidoClienteRepository pedidoRepository;

    @Autowired
    private DetallePedidoClienteRepository detalleRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private MovimientoInventarioRepository movimientoRepository;

    @Autowired
    private InventarioSucursalRepository inventarioSucursalRepository;

    @Autowired
    private SucursalRepository sucursalRepository;


    private ResponseDTO respuesta(String mensaje, Object body) {
        ResponseDTO response = new ResponseDTO();
        response.setMensaje(mensaje);
        response.setBody(body);
        return response;
    }


    // =========================================================
    // LISTAR TODOS LOS PEDIDOS DE LA SUCURSAL ACTIVA
    // =========================================================

    @Override
    public ResponseDTO listarTodos() {
        try {

            Long idSucursal = ContextoSesion.idSucursal();

            if (idSucursal == null) {
                throw new IllegalStateException(
                        "No hay una sucursal activa en la sesión"
                );
            }

            return respuesta(
                    "OK",
                    pedidoRepository.findAllByIdSucursalOrderByFechaPedidoDesc(
                            idSucursal
                    )
            );

        } catch (Exception e) {
            return respuesta(
                    "Error al listar pedidos: " + e.getMessage(),
                    null
            );
        }
    }


    // =========================================================
    // LISTAR PEDIDOS PENDIENTES DE LA SUCURSAL ACTIVA
    // =========================================================

    @Override
    public ResponseDTO listarPendientes() {
        try {

            Long idSucursal = ContextoSesion.idSucursal();

            if (idSucursal == null) {
                throw new IllegalStateException(
                        "No hay una sucursal activa en la sesión"
                );
            }

            return respuesta(
                    "OK",
                    pedidoRepository.findPendientesPorSucursal(idSucursal)
            );

        } catch (Exception e) {
            return respuesta(
                    "Error al listar pedidos pendientes: " + e.getMessage(),
                    null
            );
        }
    }


    // =========================================================
    // BUSCAR PEDIDO POR ID Y SUCURSAL
    // =========================================================

    @Override
    public ResponseDTO buscarPorId(Long idPedido) {
        try {

            Long idSucursal = ContextoSesion.idSucursal();

            if (idSucursal == null) {
                throw new IllegalStateException(
                        "No hay una sucursal activa en la sesión"
                );
            }

            Optional<PedidoCliente> pedido =
                    pedidoRepository.findByIdPedidoAndIdSucursal(
                            idPedido,
                            idSucursal
                    );

            if (!pedido.isPresent()) {
                return respuesta(
                        "Pedido no encontrado en la sucursal activa",
                        null
                );
            }

            return respuesta("OK", pedido.get());

        } catch (Exception e) {
            return respuesta(
                    "Error al consultar pedido: " + e.getMessage(),
                    null
            );
        }
    }


    // =========================================================
    // REGISTRAR PEDIDO
    // =========================================================

    @Override
    @Transactional
    public ResponseDTO registrarPedido(PedidoClienteRequestDTO request) {

        try {

            if (request == null) {
                throw new IllegalArgumentException(
                        "La solicitud está vacía"
                );
            }

            if (request.getIdCliente() == null) {
                throw new IllegalArgumentException(
                        "El cliente es obligatorio"
                );
            }

            Long idUsuarioSesion = ContextoSesion.idUsuario();
            Long idSucursalActiva = ContextoSesion.idSucursal();

            if (idUsuarioSesion == null) {
                throw new IllegalStateException(
                        "No hay un usuario autenticado en la sesión"
                );
            }

            if (idSucursalActiva == null) {
                throw new IllegalStateException(
                        "No hay una sucursal activa en la sesión"
                );
            }

            if (request.getIdUsuario() != null
                    && !request.getIdUsuario().equals(idUsuarioSesion)) {

                throw new IllegalArgumentException(
                        "El usuario enviado no corresponde al usuario autenticado"
                );
            }

            if (request.getDetalles() == null
                    || request.getDetalles().isEmpty()) {

                throw new IllegalArgumentException(
                        "Debes agregar al menos un producto al pedido"
                );
            }

            PedidoCliente pedido = new PedidoCliente();

            pedido.setIdCliente(request.getIdCliente());
            pedido.setIdUsuario(idUsuarioSesion);
            pedido.setIdSucursal(idSucursalActiva);
            pedido.setObservaciones(request.getObservaciones());
            pedido.setEstado("REGISTRADO");
            pedido.setFechaPedido(LocalDateTime.now());

            for (DetallePedidoClienteRequestDTO item : request.getDetalles()) {

                if (item.getDescripcionProducto() == null
                        || item.getDescripcionProducto().trim().isEmpty()) {

                    throw new IllegalArgumentException(
                            "La descripción del producto es obligatoria"
                    );
                }

                if (item.getCantidad() == null
                        || item.getCantidad() <= 0) {

                    throw new IllegalArgumentException(
                            "La cantidad debe ser mayor a cero"
                    );
                }

                BigDecimal precio = item.getPrecioEstimado() == null
                        ? BigDecimal.ZERO
                        : item.getPrecioEstimado();

                if (precio.compareTo(BigDecimal.ZERO) < 0) {
                    throw new IllegalArgumentException(
                            "El precio estimado no puede ser negativo"
                    );
                }

                DetallePedidoCliente detalle =
                        new DetallePedidoCliente();

                detalle.setPedido(pedido);
                detalle.setDescripcionProducto(
                        item.getDescripcionProducto().trim()
                );
                detalle.setCantidad(item.getCantidad());
                detalle.setPrecioEstimado(precio);
                detalle.setObservaciones(item.getObservaciones());

                pedido.getDetalles().add(detalle);
            }

            PedidoCliente guardado = pedidoRepository.save(pedido);

            return respuesta(
                    "Pedido registrado correctamente",
                    guardado
            );

        } catch (Exception e) {

            TransactionAspectSupport.currentTransactionStatus()
                    .setRollbackOnly();

            return respuesta(
                    "Error al registrar pedido: " + e.getMessage(),
                    null
            );
        }
    }


    // =========================================================
    // ACTUALIZAR ESTADO DEL PEDIDO
    // =========================================================

    @Override
    @Transactional
    public ResponseDTO actualizarEstado(
            Long idPedido,
            EstadoPedidoRequestDTO request
    ) {

        try {

            if (request == null || request.getEstado() == null) {
                throw new IllegalArgumentException(
                        "El estado es obligatorio"
                );
            }

            Long idSucursalActiva = ContextoSesion.idSucursal();

            if (idSucursalActiva == null) {
                throw new IllegalStateException(
                        "No hay una sucursal activa en la sesión"
                );
            }

            PedidoCliente pedido =
                    pedidoRepository.findByIdForUpdateAndSucursal(
                                    idPedido,
                                    idSucursalActiva
                            )
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "Pedido no encontrado en la sucursal activa"
                                    )
                            );

            String nuevoEstado = request.getEstado()
                    .trim()
                    .toUpperCase();

            List<String> estadosPermitidos = Arrays.asList(
                    "REGISTRADO",
                    "APARTADO",
                    "PEDIDO_PROVEEDOR",
                    "EN_ARRIBO",
                    "RECIBIDO",
                    "CANCELADO"
            );

            if (!estadosPermitidos.contains(nuevoEstado)) {
                throw new IllegalArgumentException(
                        "Estado inválido: " + nuevoEstado
                );
            }

            if ("CONVERTIDO".equals(pedido.getEstado())) {
                throw new IllegalArgumentException(
                        "El pedido ya fue convertido a producto"
                );
            }

            if ("CANCELADO".equals(pedido.getEstado())) {
                throw new IllegalArgumentException(
                        "No puedes modificar un pedido cancelado"
                );
            }

            if ("RECIBIDO".equals(nuevoEstado)) {
                pedido.setFechaRecepcion(LocalDateTime.now());
            }

            pedido.setEstado(nuevoEstado);

            if (request.getObservaciones() != null) {
                pedido.setObservaciones(request.getObservaciones());
            }

            return respuesta(
                    "Estado actualizado correctamente",
                    pedidoRepository.save(pedido)
            );

        } catch (Exception e) {

            TransactionAspectSupport.currentTransactionStatus()
                    .setRollbackOnly();

            return respuesta(
                    "Error al actualizar estado: " + e.getMessage(),
                    null
            );
        }
    }


    // =========================================================
    // CREAR INVENTARIOS INICIALES PARA UN PRODUCTO NUEVO
    // =========================================================

    private void crearInventariosIniciales(
            Producto producto,
            Integer stockMinimo
    ) {

        List<Sucursal> sucursales =
                sucursalRepository.findByActivaTrueOrderByNombreAsc();

        if (sucursales == null || sucursales.isEmpty()) {
            throw new IllegalStateException(
                    "No existen sucursales activas para crear el inventario"
            );
        }

        for (Sucursal sucursal : sucursales) {

            InventarioSucursal inventario =
                    new InventarioSucursal();

            inventario.setIdSucursal(sucursal.getId());
            inventario.setIdProducto(producto.getIdProducto());
            inventario.setStock(0);
            inventario.setStockMinimo(
                    stockMinimo != null ? stockMinimo : 0
            );

            inventarioSucursalRepository.save(inventario);
        }
    }


    // =========================================================
    // CONVERTIR DETALLE DEL PEDIDO EN PRODUCTO
    // =========================================================

    @Override
    @Transactional
    public ResponseDTO convertirProducto(
            Long idPedido,
            Long idDetallePedido,
            RegistrarProductoPedidoDTO request
    ) {

        try {

            if (request == null) {
                throw new IllegalArgumentException(
                        "Debes proporcionar los datos del producto"
                );
            }

            Long idSucursalActiva = ContextoSesion.idSucursal();
            Long idUsuarioSesion = ContextoSesion.idUsuario();

            if (idUsuarioSesion == null) {
                throw new IllegalStateException(
                        "No hay un usuario autenticado"
                );
            }

            if (idSucursalActiva == null) {
                throw new IllegalStateException(
                        "No hay una sucursal activa en la sesión"
                );
            }

            // Buscar el pedido únicamente en la sucursal activa
            PedidoCliente pedido =
                    pedidoRepository.findByIdForUpdateAndSucursal(
                                    idPedido,
                                    idSucursalActiva
                            )
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "Pedido no encontrado en la sucursal activa"
                                    )
                            );

            if (!"RECIBIDO".equals(pedido.getEstado())) {
                throw new IllegalArgumentException(
                        "El pedido debe estar en estado RECIBIDO"
                );
            }

            // Buscar y validar el detalle
            DetallePedidoCliente detalle =
                    detalleRepository.findById(idDetallePedido)
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "Detalle de pedido no encontrado"
                                    )
                            );

            if (detalle.getPedido() == null
                    || !idPedido.equals(
                    detalle.getPedido().getIdPedido()
            )) {

                throw new IllegalArgumentException(
                        "El detalle no pertenece al pedido indicado"
                );
            }

            if (detalle.getIdProducto() != null) {
                throw new IllegalArgumentException(
                        "Este detalle ya fue convertido a producto"
                );
            }

            // Validar código
            String codigo = request.getCodigo() == null
                    ? null
                    : request.getCodigo().trim();

            if (codigo == null || codigo.isEmpty()) {
                throw new IllegalArgumentException(
                        "El código del producto es obligatorio"
                );
            }

            // Validar nombre
            String nombre = request.getNombre() == null
                    ? detalle.getDescripcionProducto()
                    : request.getNombre().trim();

            if (nombre == null || nombre.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "El nombre del producto es obligatorio"
                );
            }

            // Validar cantidad recibida
            int cantidad = request.getCantidadRecibida() == null
                    ? detalle.getCantidad()
                    : request.getCantidadRecibida();

            if (cantidad <= 0) {
                throw new IllegalArgumentException(
                        "La cantidad recibida debe ser mayor a cero"
                );
            }

            // Buscar producto en el catálogo compartido
            Producto producto = productoRepository
                    .findByCodigo(codigo)
                    .orElse(null);

            boolean productoNuevo = producto == null;

            if (productoNuevo) {

                producto = new Producto();

                producto.setCodigo(codigo);
                producto.setNombre(nombre);

                producto.setDescripcion(
                        request.getDescripcion() != null
                                ? request.getDescripcion()
                                : detalle.getDescripcionProducto()
                );

                producto.setIdCategoria(request.getIdCategoria());

                producto.setPrecioCompra(
                        request.getPrecioCompra() != null
                                ? request.getPrecioCompra()
                                : detalle.getPrecioEstimado()
                );

                producto.setPrecioVenta(
                        request.getPrecioVenta() != null
                                ? request.getPrecioVenta()
                                : BigDecimal.ZERO
                );

                // El stock global no se utiliza como inventario real
                producto.setStock(0);

                producto.setStockMinimo(
                        request.getStockMinimo() != null
                                ? request.getStockMinimo()
                                : 0
                );

                producto.setActivo(true);

            } else {

                if (producto.getActivo() == null
                        || !producto.getActivo()) {

                    throw new IllegalArgumentException(
                            "El producto encontrado está inactivo"
                    );
                }
            }

            // Guardar o recuperar el producto del catálogo
            Producto productoGuardado =
                    productoRepository.save(producto);

            // Si es nuevo, crear inventario en todas las sucursales activas
            if (productoNuevo) {

                crearInventariosIniciales(
                        productoGuardado,
                        request.getStockMinimo() != null
                                ? request.getStockMinimo()
                                : 0
                );
            }

            // Recuperar inventario de la sucursal activa con bloqueo
            InventarioSucursal inventario =
                    inventarioSucursalRepository.findByIdForUpdate(
                            idSucursalActiva,
                            productoGuardado.getIdProducto()
                    ).orElse(null);

            // Si el producto ya existía pero no tenía inventario
            // en esta sucursal, crear el registro faltante
            if (inventario == null) {

                inventario = new InventarioSucursal();

                inventario.setIdSucursal(idSucursalActiva);
                inventario.setIdProducto(
                        productoGuardado.getIdProducto()
                );
                inventario.setStock(0);

                inventario.setStockMinimo(
                        request.getStockMinimo() != null
                                ? request.getStockMinimo()
                                : productoGuardado.getStockMinimo() != null
                                ? productoGuardado.getStockMinimo()
                                : 0
                );
            }

            if (inventario.getStock() == null) {
                inventario.setStock(0);
            }

            // Incrementar únicamente el stock de la sucursal activa
            inventario.setStock(
                    inventario.getStock() + cantidad
            );

            inventarioSucursalRepository.save(inventario);

            // Registrar movimiento de entrada en la sucursal activa
            MovimientoInventario movimiento =
                    new MovimientoInventario();

            movimiento.setIdProducto(
                    productoGuardado.getIdProducto()
            );

            movimiento.setIdUsuario(idUsuarioSesion);
            movimiento.setIdSucursal(idSucursalActiva);
            movimiento.setTipo("ENTRADA");
            movimiento.setCantidad(cantidad);

            movimiento.setMotivo(
                    request.getMotivo() != null
                            && !request.getMotivo().trim().isEmpty()
                            ? request.getMotivo()
                            : "Entrada por pedido de cliente #" + idPedido
            );

            movimiento.setFecha(LocalDateTime.now());

            movimientoRepository.save(movimiento);

            // Relacionar el detalle con el producto
            detalle.setIdProducto(
                    productoGuardado.getIdProducto()
            );

            detalleRepository.save(detalle);

            // Consultar los detalles del pedido
            List<DetallePedidoCliente> detalles =
                    detalleRepository.findByPedido_IdPedido(idPedido);

            // Comprobar si todos los detalles fueron convertidos
            boolean todosConvertidos = true;

            for (DetallePedidoCliente item : detalles) {

                if (item.getIdProducto() == null) {
                    todosConvertidos = false;
                    break;
                }
            }

            // Cerrar pedido cuando todos sus detalles estén convertidos
            if (todosConvertidos) {

                pedido.setEstado("CONVERTIDO");
                pedido.setFechaConversion(LocalDateTime.now());

                pedidoRepository.save(pedido);
            }

            return respuesta(
                    productoNuevo
                            ? "Producto creado y entrada de inventario registrada en la sucursal activa"
                            : "Entrada de inventario registrada correctamente en la sucursal activa",
                    productoGuardado
            );

        } catch (Exception e) {

            TransactionAspectSupport.currentTransactionStatus()
                    .setRollbackOnly();

            return respuesta(
                    "Error al convertir pedido en producto: "
                            + e.getMessage(),
                    null
            );
        }
    }
}
