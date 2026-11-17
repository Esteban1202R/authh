package com.ecommerce.catalogo.infraestructure.driver_adapters.jpa_repository;

import com.ecommerce.catalogo.domain.exception.ValidacionNegocioException;
import com.ecommerce.catalogo.domain.model.ItemCarrito;
import com.ecommerce.catalogo.domain.model.Producto;
import com.ecommerce.catalogo.domain.model.gateway.ProductoGateway;
import com.ecommerce.catalogo.infraestructure.mapper.MapperProducto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ProductoDataGatewayImpl implements ProductoGateway {

    private final MapperProducto mapperProducto;
    private final ProductoDataJpaRepository repository;
    private final ItemCarritoDataJpaRepository itemRepository;

    @Override
    public Producto guardarProducto(Producto producto) {
        ProductoData productoData = mapperProducto.toData(producto);
        return mapperProducto.toProducto(repository.save(productoData));
    }

    @Override
    public Producto buscarPorIdProducto(Long idProducto) {
        return repository.findById(idProducto)
                .map(mapperProducto::toProducto)
                .orElse(new Producto());
    }

    @Override
    public List<Producto> listarProductos() {
        List<Producto> productos = new ArrayList<>();

        for (ProductoData productoData : repository.findAll()) {
            productos.add(mapperProducto.toProducto(productoData));
        }

        return productos;
    }

    @Override
    public Producto actualizarProducto(Producto producto) {
        return guardarProducto(producto);
    }

    @Override
    public void eliminarPorIdProducto(Long idProducto) {
        repository.deleteById(idProducto);
    }

    @Override
    public boolean estaEnAlgunCarrito(Long idProducto) {
        return itemRepository.existsByIdProducto(idProducto);
    }

    // una sola transaccion: si un producto no alcanza se deshacen los descuentos anteriores
    @Override
    @Transactional
    public void descontarStock(List<ItemCarrito> items) {
        for (ItemCarrito item : items) {
            if (repository.descontarStock(item.getIdProducto(), item.getCantidad()) == 0) {
                throw new ValidacionNegocioException("Stock insuficiente para el producto " + item.getNombreProducto());
            }
        }
    }

    @Override
    @Transactional
    public void devolverStock(List<ItemCarrito> items) {
        for (ItemCarrito item : items) {
            repository.devolverStock(item.getIdProducto(), item.getCantidad());
        }
    }
}
