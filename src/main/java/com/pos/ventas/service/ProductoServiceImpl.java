
package com.pos.ventas.service;

import com.pos.ventas.dto.ResponseDTO;
import com.pos.ventas.entity.InventarioSucursal;
import com.pos.ventas.entity.Producto;
import com.pos.ventas.entity.Sucursal;
import com.pos.ventas.repository.InventarioSucursalRepository;
import com.pos.ventas.repository.ProductoRepository;
import com.pos.ventas.repository.SucursalRepository;
import com.pos.ventas.security.ContextoSesion;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ProductoServiceImpl implements ProductoService {

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private InventarioSucursalRepository inventarioSucursalRepository;

    @Autowired
    private SucursalRepository sucursalRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public ResponseDTO listarProductos() {
        ResponseDTO response = new ResponseDTO();

        try {
            Long idSucursal = ContextoSesion.idSucursal();

            // Consultar únicamente los productos visibles para esta sucursal.
            List<Producto> productos =
                    productoRepository.findProductosVisiblesPorSucursal(idSucursal);

            // Obtener el inventario de la sucursal activa.
            List<InventarioSucursal> inventarios =
                    inventarioSucursalRepository.findByIdSucursal(idSucursal);

            Map<Long, InventarioSucursal> inventariosPorProducto =
                    new HashMap<Long, InventarioSucursal>();

            for (InventarioSucursal inventario : inventarios) {
                inventariosPorProducto.put(
                        inventario.getIdProducto(),
                        inventario
                );
            }

            List<Producto> resultado = new ArrayList<Producto>();

            for (Producto producto : productos) {

                InventarioSucursal inventario =
                        inventariosPorProducto.get(producto.getIdProducto());

                int stockSucursal = 0;
                int stockMinimoSucursal = 0;

                if (inventario != null) {

                    if (inventario.getStock() != null) {
                        stockSucursal = inventario.getStock();
                    }

                    if (inventario.getStockMinimo() != null) {
                        stockMinimoSucursal = inventario.getStockMinimo();
                    }
                }

                // Mostrar el inventario correspondiente a la sucursal activa.
                producto.setStock(stockSucursal);
                producto.setStockMinimo(stockMinimoSucursal);

                resultado.add(producto);
            }

            response.setMensaje("OK");
            response.setBody(resultado);

        } catch (Exception e) {
            response.setMensaje(
                    "Error al listar productos: " + e.getMessage()
            );
            response.setBody(null);
        }

        return response;
    }

    @Override
    public ResponseDTO buscarPorId(Long id) {
        ResponseDTO response = new ResponseDTO();

        try {
            Long idSucursal = ContextoSesion.idSucursal();

            Optional<Producto> productoOptional =
                    productoRepository.findById(id);

            if (!productoOptional.isPresent()) {
                response.setMensaje(
                        "Producto no encontrado con el ID: " + id
                );
                response.setBody(null);
                return response;
            }

            Producto producto = productoOptional.get();

            Optional<InventarioSucursal> inventarioOptional =
                    inventarioSucursalRepository
                            .findByIdSucursalAndIdProducto(
                                    idSucursal,
                                    producto.getIdProducto()
                            );

            int stock = 0;
            int stockMinimo = 0;

            if (inventarioOptional.isPresent()) {
                InventarioSucursal inventario = inventarioOptional.get();

                if (inventario.getStock() != null) {
                    stock = inventario.getStock();
                }

                if (inventario.getStockMinimo() != null) {
                    stockMinimo = inventario.getStockMinimo();
                }
            }

            producto.setStock(stock);
            producto.setStockMinimo(stockMinimo);

            response.setMensaje("OK");
            response.setBody(producto);

        } catch (Exception e) {
            response.setMensaje(
                    "Error al buscar el producto: " + e.getMessage()
            );
            response.setBody(null);
        }

        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseDTO insertarProducto(Producto request) {
        ResponseDTO response = new ResponseDTO();

        try {
            if (request == null) {
                response.setMensaje("El producto no puede ser nulo");
                response.setBody(null);
                return response;
            }

            if (request.getCodigo() != null
                    && productoRepository.existsByCodigo(request.getCodigo())) {

                response.setMensaje(
                        "Ya existe un producto registrado con el código: "
                                + request.getCodigo()
                );
                response.setBody(null);
                return response;
            }

            Long idSucursalActual = ContextoSesion.idSucursal();

            // Obtener todas las sucursales activas.
            List<Sucursal> sucursales =
                    sucursalRepository.findByActivaTrueOrderByNombreAsc();

            if (sucursales == null || sucursales.isEmpty()) {
                response.setMensaje(
                        "No existen sucursales activas para registrar el inventario"
                );
                response.setBody(null);
                return response;
            }

            boolean existeSucursalActual = false;

            for (Sucursal sucursal : sucursales) {
                if (sucursal.getId().equals(idSucursalActual)) {
                    existeSucursalActual = true;
                    break;
                }
            }

            if (!existeSucursalActual) {
                response.setMensaje(
                        "La sucursal activa de la sesión no está disponible"
                );
                response.setBody(null);
                return response;
            }

            int stockInicial = request.getStock() != null
                    ? request.getStock()
                    : 0;

            int stockMinimoInicial = request.getStockMinimo() != null
                    ? request.getStockMinimo()
                    : 0;

            if (request.getActivo() == null) {
                request.setActivo(true);
            }

            // El stock no se guarda como inventario global del producto.
            request.setStock(0);
            request.setStockMinimo(0);

            // Registrar una sola vez el producto en el catálogo compartido.
            Producto productoGuardado = productoRepository.save(request);

            entityManager.flush();

            // Crear una instancia de inventario por cada sucursal activa.
            for (Sucursal sucursal : sucursales) {

                InventarioSucursal inventario = new InventarioSucursal();

                inventario.setIdSucursal(sucursal.getId());
                inventario.setIdProducto(productoGuardado.getIdProducto());

                if (sucursal.getId().equals(idSucursalActual)) {
                    inventario.setStock(stockInicial);
                    inventario.setStockMinimo(stockMinimoInicial);
                } else {
                    inventario.setStock(0);
                    inventario.setStockMinimo(stockMinimoInicial);
                }

                inventarioSucursalRepository.save(inventario);
            }

            // Desacoplar el producto para preparar la respuesta sin
            // modificar nuevamente el stock global de la tabla productos.
            entityManager.flush();
            entityManager.detach(productoGuardado);

            productoGuardado.setStock(stockInicial);
            productoGuardado.setStockMinimo(stockMinimoInicial);

            response.setMensaje("OK");
            response.setBody(productoGuardado);

        } catch (Exception e) {
            entityManager.clear();

            response.setMensaje(
                    "Error al insertar producto: " + e.getMessage()
            );
            response.setBody(null);

            // Si hubo un error al crear inventarios, revertir también
            // el registro del producto.
            org.springframework.transaction.interceptor
                    .TransactionAspectSupport
                    .currentTransactionStatus()
                    .setRollbackOnly();
        }

        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseDTO actualizarProducto(Long id, Producto request) {
        ResponseDTO response = new ResponseDTO();

        try {
            if (request == null) {
                response.setMensaje("El producto no puede ser nulo");
                response.setBody(null);
                return response;
            }

            Long idSucursal = ContextoSesion.idSucursal();

            Optional<Producto> productoOptional =
                    productoRepository.findById(id);

            if (!productoOptional.isPresent()) {
                response.setMensaje(
                        "Producto no encontrado para actualizar con ID: " + id
                );
                response.setBody(null);
                return response;
            }

            Producto producto = productoOptional.get();

            Optional<InventarioSucursal> inventarioOptional =
                    inventarioSucursalRepository
                            .findByIdSucursalAndIdProducto(
                                    idSucursal,
                                    producto.getIdProducto()
                            );

            InventarioSucursal inventario;

            if (inventarioOptional.isPresent()) {
                inventario = inventarioOptional.get();
            } else {
                // Si todavía no existe inventario para esta sucursal,
                // crearlo sin afectar el inventario de las demás.
                inventario = new InventarioSucursal();
                inventario.setIdSucursal(idSucursal);
                inventario.setIdProducto(producto.getIdProducto());
                inventario.setStock(0);
                inventario.setStockMinimo(0);
            }

            // Actualizar datos compartidos del catálogo.
            producto.setCodigo(request.getCodigo());
            producto.setNombre(request.getNombre());
            producto.setDescripcion(request.getDescripcion());
            producto.setIdCategoria(request.getIdCategoria());
            producto.setPrecioCompra(request.getPrecioCompra());
            producto.setPrecioVenta(request.getPrecioVenta());

            if (request.getActivo() != null) {
                producto.setActivo(request.getActivo());
            }

            // Actualizar exclusivamente el inventario de la sucursal activa.
            if (request.getStock() != null) {
                inventario.setStock(request.getStock());
            }

            if (request.getStockMinimo() != null) {
                inventario.setStockMinimo(request.getStockMinimo());
            }

            productoRepository.save(producto);
            inventarioSucursalRepository.save(inventario);

            entityManager.flush();

            int stockActual = inventario.getStock() != null
                    ? inventario.getStock()
                    : 0;

            int stockMinimoActual = inventario.getStockMinimo() != null
                    ? inventario.getStockMinimo()
                    : 0;

            // Evitar que el stock de la sucursal se persista en productos.
            entityManager.detach(producto);

            producto.setStock(stockActual);
            producto.setStockMinimo(stockMinimoActual);

            response.setMensaje("OK");
            response.setBody(producto);

        } catch (Exception e) {
            entityManager.clear();

            response.setMensaje(
                    "Error al actualizar producto: " + e.getMessage()
            );
            response.setBody(null);

            org.springframework.transaction.interceptor
                    .TransactionAspectSupport
                    .currentTransactionStatus()
                    .setRollbackOnly();
        }

        return response;
    }

    @Override
    @Transactional
    public ResponseDTO eliminarLogicoProducto(Long id) {
        ResponseDTO response = new ResponseDTO();

        try {
            Optional<Producto> productoOptional =
                    productoRepository.findById(id);

            if (!productoOptional.isPresent()) {
                response.setMensaje(
                        "Producto no encontrado con ID: " + id
                );
                response.setBody(null);
                return response;
            }

            Producto producto = productoOptional.get();

            // El producto pertenece al catálogo compartido,
            // por lo tanto el borrado lógico aplica a todas las sucursales.
            producto.setActivo(false);

            Producto productoActualizado =
                    productoRepository.save(producto);

            response.setMensaje("OK");
            response.setBody(productoActualizado);

        } catch (Exception e) {
            response.setMensaje(
                    "Error al realizar el borrado lógico: " + e.getMessage()
            );
            response.setBody(null);
        }

        return response;
    }
}
