-- Execute automatiquement par l'image postgres au premier demarrage (volume vide).
-- La base restaurant_menu est deja creee via POSTGRES_DB.
CREATE USER order_user WITH PASSWORD 'order_password';
CREATE DATABASE restaurant_order OWNER order_user;
