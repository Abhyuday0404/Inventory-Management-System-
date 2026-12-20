# TechTrove: Inventory Management System

A Java desktop app for an electronics store, with separate customer and admin views on a shared MySQL database.

## Features

- **Customers:** browse and filter products, manage a cart, check out, view order history and leave feedback
- **Admins:** add, edit and delete products, and review orders and feedback
- **Validation:** custom exceptions for invalid prices, quantities, product IDs and out-of-stock items

## Stack

Java 8+, Swing, JDBC, MySQL, NetBeans (Ant)

## Run it

1. Open the project in NetBeans.
2. Download [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/) and add it to the project libraries. The saved path points to another computer, so replace it.
3. Start MySQL and run `app.TechTroveApp`.
4. Enter your database details when asked.

This is a learning project: login is a role picker without passwords, and payments are only recorded, not processed.

## Where things are

| Package | Contents |
| :-- | :-- |
| `gui` | Swing screens |
| `managers` | Product, cart, order, payment and feedback logic |
| `models` | Data classes |
| `db` | Connection and schema setup |
| `exceptions` | Custom exceptions |
