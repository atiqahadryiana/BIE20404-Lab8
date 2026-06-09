-- Lab 8 - Database Setup
-- Run this once in MySQL before launching StudentTransactionApp.

CREATE DATABASE IF NOT EXISTS swing_lab;

USE swing_lab;

CREATE TABLE IF NOT EXISTS students (
    id    INT PRIMARY KEY,
    name  VARCHAR(50),
    grade VARCHAR(5)
);
