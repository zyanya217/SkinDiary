package app.skindiary.data.product

import app.skindiary.domain.Product
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProductRepository @Inject constructor(
    private val dao: ProductDao,
) {
    val products: Flow<List<Product>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun find(id: Long): Product? = dao.findById(id)?.toDomain()

    suspend fun save(product: Product) = dao.upsert(product.toEntity())

    suspend fun delete(id: Long) = dao.deleteById(id)
}
