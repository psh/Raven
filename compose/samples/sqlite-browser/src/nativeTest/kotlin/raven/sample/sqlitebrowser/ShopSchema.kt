package raven.sample.sqlitebrowser

import co.touchlab.sqliter.DatabaseConfiguration
import co.touchlab.sqliter.JournalMode
import co.touchlab.sqliter.NO_VERSION_CHECK
import co.touchlab.sqliter.createDatabaseManager
import co.touchlab.sqliter.withTransaction
import platform.posix.remove

// A shop's schema, larger than the demo's, for the diagram's layout: 24 tables, a cycle (warehouse
// and employee refer to each other), self-references (customer, category, employee), and links
// that skip layers (orders to address, review to customer). No rows: the layout reads only the schema.

val ShopSchema = listOf(
    "CREATE TABLE currency (id INTEGER PRIMARY KEY, code TEXT NOT NULL)",
    "CREATE TABLE country (id INTEGER PRIMARY KEY, name TEXT NOT NULL, currency_id INTEGER REFERENCES currency(id))",
    "CREATE TABLE region (id INTEGER PRIMARY KEY, name TEXT, country_id INTEGER REFERENCES country(id))",
    "CREATE TABLE address (id INTEGER PRIMARY KEY, line1 TEXT, city TEXT, postcode TEXT, region_id INTEGER REFERENCES region(id))",
    "CREATE TABLE customer (id INTEGER PRIMARY KEY, name TEXT, email TEXT, address_id INTEGER REFERENCES address(id), referred_by INTEGER REFERENCES customer(id))",
    "CREATE TABLE supplier (id INTEGER PRIMARY KEY, name TEXT, address_id INTEGER REFERENCES address(id))",
    "CREATE TABLE category (id INTEGER PRIMARY KEY, name TEXT, parent_id INTEGER REFERENCES category(id))",
    "CREATE TABLE product (id INTEGER PRIMARY KEY, name TEXT, price REAL, category_id INTEGER REFERENCES category(id), supplier_id INTEGER REFERENCES supplier(id))",
    "CREATE TABLE tag (id INTEGER PRIMARY KEY, name TEXT)",
    "CREATE TABLE product_tag (product_id INTEGER REFERENCES product(id), tag_id INTEGER REFERENCES tag(id), PRIMARY KEY (product_id, tag_id))",
    "CREATE TABLE warehouse (id INTEGER PRIMARY KEY, name TEXT, address_id INTEGER REFERENCES address(id), manager_id INTEGER REFERENCES employee(id))",
    "CREATE TABLE employee (id INTEGER PRIMARY KEY, name TEXT, warehouse_id INTEGER REFERENCES warehouse(id), manager_id INTEGER REFERENCES employee(id))",
    "CREATE TABLE stock (product_id INTEGER REFERENCES product(id), warehouse_id INTEGER REFERENCES warehouse(id), quantity INTEGER, PRIMARY KEY (product_id, warehouse_id))",
    "CREATE TABLE orders (id INTEGER PRIMARY KEY, placed TEXT, customer_id INTEGER REFERENCES customer(id), ship_to INTEGER REFERENCES address(id), taken_by INTEGER REFERENCES employee(id))",
    "CREATE TABLE order_line (id INTEGER PRIMARY KEY, order_id INTEGER REFERENCES orders(id), product_id INTEGER REFERENCES product(id), quantity INTEGER, price REAL)",
    "CREATE TABLE payment_method (id INTEGER PRIMARY KEY, name TEXT)",
    "CREATE TABLE payment (id INTEGER PRIMARY KEY, order_id INTEGER REFERENCES orders(id), method_id INTEGER REFERENCES payment_method(id), amount REAL)",
    "CREATE TABLE carrier (id INTEGER PRIMARY KEY, name TEXT)",
    "CREATE TABLE shipment (id INTEGER PRIMARY KEY, order_id INTEGER REFERENCES orders(id), warehouse_id INTEGER REFERENCES warehouse(id), carrier_id INTEGER REFERENCES carrier(id))",
    "CREATE TABLE shipment_line (shipment_id INTEGER REFERENCES shipment(id), order_line_id INTEGER REFERENCES order_line(id), quantity INTEGER)",
    "CREATE TABLE review (id INTEGER PRIMARY KEY, product_id INTEGER REFERENCES product(id), customer_id INTEGER REFERENCES customer(id), stars INTEGER, body TEXT)",
    "CREATE TABLE coupon (id INTEGER PRIMARY KEY, code TEXT, percent INTEGER)",
    "CREATE TABLE order_coupon (order_id INTEGER REFERENCES orders(id), coupon_id INTEGER REFERENCES coupon(id))",
    "CREATE TABLE refund (id INTEGER PRIMARY KEY, payment_id INTEGER REFERENCES payment(id), order_line_id INTEGER REFERENCES order_line(id), amount REAL)",
)

/** Makes the shop's empty tables at [path], replacing what is there. */
fun createShop(path: String) {
    remove(path)
    val config = DatabaseConfiguration(
        name = path.substringAfterLast('/'),
        version = NO_VERSION_CHECK,
        create = {},
        journalMode = JournalMode.DELETE,
        extendedConfig = DatabaseConfiguration.Extended(basePath = path.substringBeforeLast('/', ".")),
    )
    val connection = createDatabaseManager(config).createMultiThreadedConnection()
    try {
        connection.withTransaction { db -> ShopSchema.forEach { db.rawExecSql(it) } }
    } finally {
        connection.close()
    }
}
