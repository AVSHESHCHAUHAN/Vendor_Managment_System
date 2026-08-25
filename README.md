# Vendor Management System (Java) — College OOP Project

A Java application demonstrating the four pillars of Object-Oriented Programming (OOP), along with association, aggregation, custom exceptions, and interface-based design.

The project provides two front ends using the same model and service classes:

- **Web UI** — HTML/CSS/JavaScript frontend with a built-in Java HTTP server
- **Console UI** — Interactive command-line application

No external Java frameworks or internet downloads are required.

## Features

- Admin login and identity management
- Vendor registration and management
- Product/service management with stock tracking
- Purchase order creation and status management
- Invoice generation
- Payment recording and tracking
- Vendor ratings and average rating calculation
- Search and filtering by vendor, category, rating, and product
- Dashboard and reporting
- Custom checked and unchecked exceptions
- Interface-based design
- In-memory data storage
- Demo data automatically seeded on startup

## Web UI — Recommended for Demo

The web application uses Java's built-in `com.sun.net.httpserver` package, so no external framework is required.

### Windows PowerShell

From the project root:

```powershell
cd src
javac -d ..\out (Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName })
Copy-Item ..\public ..\out -Recurse -Force
cd ..\out
java web.WebServer
```

Then open:

```
http://localhost:8080
```

The server automatically seeds demo vendors, products, a purchase order, invoice, payment, and ratings.

The following screens are available:

- Dashboard
- Vendors
- Products
- Purchase Orders
- Invoices & Payments
- Ratings

All screens communicate with the Java backend. Browser actions call real methods in `VendorManagementService`.

### Linux/macOS

```bash
cd src
javac -d ../out $(find . -name "*.java")
cp -r ../public ../out/
cd ../out
java web.WebServer
```

Open `http://localhost:8080` in your browser.

## Console Application

### Windows PowerShell

```powershell
cd src
javac -d ..\out (Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName })
cd ..\out
java Main
```

### Linux/macOS

```bash
cd src
javac -d ../out $(find . -name "*.java")
cd ../out
java Main
```

The application starts with demo data, allowing the dashboard to be demonstrated immediately.

## Web Architecture

```
Browser
(public/index.html, style.css, app.js)
        |
        | fetch() -> JSON over HTTP
        v
web/WebServer.java
        |
        | calls service methods
        v
service/VendorManagementService.java
        |
        | manages business logic
        v
model/*.java
```

The web server acts only as the HTTP layer. Business logic remains inside `VendorManagementService`, which is also used by the console application.

This separation provides a useful OOP and software-design point for a viva:

> The console UI and web UI are two different views that use the same OOP model and service layer. This avoids duplicating business logic between the two interfaces.

## API Endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/vendors` | List vendors |
| POST | `/api/vendors` | Register a vendor |
| GET | `/api/products?vendorId=` | List products, optionally by vendor |
| POST | `/api/products` | Add a product |
| GET | `/api/orders` | List purchase orders |
| POST | `/api/orders` | Create a purchase order |
| POST | `/api/orders/status` | Update order status |
| GET | `/api/invoices` | List invoices |
| POST | `/api/invoices` | Generate an invoice from an order |
| POST | `/api/payments` | Record a payment against an invoice |
| POST | `/api/ratings` | Rate a vendor |
| GET | `/api/report` | Dashboard totals and top vendors |

## Project Structure

```
VendorManagementSystem/
│
├── public/
│   ├── index.html
│   ├── style.css
│   └── app.js
│
├── src/
│   ├── Main.java
│   │
│   ├── enums/
│   │   ├── OrderStatus.java
│   │   ├── PaymentStatus.java
│   │   └── UserRole.java
│   │
│   ├── interfaces/
│   │   ├── Payable.java
│   │   ├── Notifiable.java
│   │   └── Reportable.java
│   │
│   ├── model/
│   │   ├── User.java
│   │   ├── Admin.java
│   │   ├── Vendor.java
│   │   ├── Product.java
│   │   ├── PurchaseOrder.java
│   │   ├── Invoice.java
│   │   ├── Payment.java
│   │   └── VendorRating.java
│   │
│   ├── service/
│   │   └── VendorManagementService.java
│   │
│   ├── exception/
│   │   ├── VendorNotFoundException.java
│   │   └── InvalidDataException.java
│   │
│   └── web/
│       └── WebServer.java
│
└── out/
    └── # Generated .class files
```

## Class Diagram

```
                    <<abstract>>
                         User
              -------------------------
              - userId: int
              - name: String
              - email: String
              - password: String
              - role: UserRole
              -------------------------
              + getDashboardSummary()
              + notifyUser(msg)
                       /\
                       |
                inheritance
                  /         \
                 /           \
             Admin          Vendor
             - accessLevel  - businessName
                            - gstNumber
                            - category
                            - products
                            - ratings


 Product
    |
    | vendorId
    v
 Vendor

 PurchaseOrder
    |
    +-- OrderLine
    |
    +-- vendorId

 Invoice
    |
    +-- payments
    |
    implements
    v
 <<interface>>
    Payable

 Payment
    |
    +-- invoiceId

 VendorRating
    |
    +-- vendorId


 VendorManagementService
    |
    +-- admins
    +-- vendors
    +-- purchaseOrders
    +-- invoices
    +-- payments
    |
    implements
    v
 <<interface>>
    Reportable
```

## OOP Concepts Demonstrated

| Concept | Where | Implementation |
|---|---|---|
| Encapsulation | `User`, `Product`, `Invoice` | Fields are private and accessed through methods. Setters perform validation where required. Passwords cannot be retrieved through a getter. |
| Inheritance | `Admin extends User`, `Vendor extends User` | Common user functionality is inherited instead of duplicated. |
| Abstraction | `User`, `Payable`, `Notifiable`, `Reportable` | Abstract classes and interfaces define required behaviour without exposing implementation details. |
| Polymorphism | `notifyUser()` and `broadcastNotification()` | A `List<User>` can contain different user types, and Java selects the appropriate overridden method at runtime. |
| Association | `Product.vendorId`, `Payment.invoiceId`, `PurchaseOrder.vendorId` | Objects are related through references/IDs without necessarily owning each other's lifecycle. |
| Aggregation | `Vendor` and `VendorManagementService` | Collections hold objects that can conceptually exist independently. |
| Custom Exceptions | `VendorNotFoundException`, `InvalidDataException` | Project-specific exceptions provide meaningful error handling. |

## Detailed OOP Explanation

### Encapsulation

Classes such as `User`, `Product`, and `Invoice` keep their fields private.

Validation is performed inside methods. For example:

- Product prices cannot be negative.
- User passwords must satisfy the required length.
- Password values cannot be retrieved through a public getter.

This protects the internal state of objects.

### Inheritance

`Admin` and `Vendor` both extend the abstract `User` class:

```
User
├── Admin
└── Vendor
```

Common properties such as ID, name, email, password, and role are implemented once in `User`.

### Abstraction

The project uses both an abstract class and interfaces:

```
abstract User
interface Payable
interface Notifiable
interface Reportable
```

For example, `Invoice implements Payable`, while `VendorManagementService implements Reportable`.

### Polymorphism

`Admin` and `Vendor` provide their own implementation of `notifyUser()`.

The service can work with:

```java
List<User>
```

and call:

```java
user.notifyUser(message);
```

Java determines which implementation should execute at runtime based on the actual object type.

### Association

Examples include:

```
Product -> Vendor
Payment -> Invoice
PurchaseOrder -> Vendor
```

The related objects do not necessarily control each other's lifecycle.

### Aggregation

`Vendor` contains collections of products and ratings, while `VendorManagementService` maintains collections of vendors, orders, invoices, payments, and other objects.

These objects can conceptually exist independently of the collection that references them.

## Main Functional Modules

**Vendor Management**
- Register vendors
- Search vendors
- Filter vendors
- View vendor information
- Calculate vendor ratings

**Product Management**
- Add products to vendors
- Track stock
- Search products
- Filter products by vendor

**Purchase Orders**
- Create purchase orders
- Add order line items
- Track order status
- Associate orders with vendors and products

**Invoices**
- Generate invoices from purchase orders
- Calculate invoice totals
- Track paid and pending amounts

**Payments**
- Record payments against invoices
- Maintain payment history
- Track payment status

**Ratings**
- Rate vendors from 1–5
- Add rating remarks
- Calculate average vendor ratings

**Reports**

The dashboard/report functionality provides information such as:

- Total invoiced amount
- Total collected amount
- Pending amount
- Vendor statistics
- Top-rated vendors

## Custom Exceptions

The project includes custom exceptions for clearer error handling.

**VendorNotFoundException**
A checked exception used when an operation requires a vendor that does not exist.

**InvalidDataException**
An unchecked exception used when supplied data violates application rules.

Using project-specific exceptions makes errors more meaningful than relying only on generic `Exception` or `RuntimeException`.

## Demo Data

The application automatically creates sample data during startup, including:

- Demo vendors
- Demo products
- Purchase orders
- Invoices
- Payments
- Vendor ratings

This allows the application to be demonstrated without manually entering all data first.

## Requirements

- Java JDK 21 or later recommended
- No external Java framework required
- No database required
- No internet connection required to run the Java backend

Verify Java installation with:

```bash
java -version
javac -version
```

On Windows, use PowerShell-compatible compilation commands shown above. The `$(find ...)` command in the original Unix/Linux instructions is not valid PowerShell syntax.

## Future Improvements

Possible extensions for the project include:

- Add database persistence using JDBC
- Replace in-memory collections with a relational database
- Implement a proper purchase-order state machine
- Add role-based authentication and authorization
- Add Swing or JavaFX desktop UI
- Convert the HTTP layer into a Spring Boot REST API
- Add automated unit and integration tests
- Add password hashing and secure authentication
- Add persistent audit logging

## Viva / Presentation Points

The following points are useful when explaining the project:

**Why use an abstract `User` class?**
Admin and Vendor share common user properties and behaviour, so the common implementation is placed in the parent class.

**Why use interfaces?**
Interfaces such as `Payable`, `Notifiable`, and `Reportable` define capabilities independently of class inheritance.

**Where is polymorphism used?**
`notifyUser()` is overridden by different user types and invoked through a common `User` reference.

**Why have a service layer?**
It keeps business logic separate from the user interface.

**Why can both web and console applications use the same logic?**
Both call `VendorManagementService`, so the core business rules are not tied to either UI.

**Why use custom exceptions?**
They communicate application-specific failures more clearly and make error handling easier to understand.

## License

This project was created as a college OOP project for educational and demonstration purposes.
