<?php
/**
 * SmartBachat Plus — HostKarle Subfolder Config Template
 *
 * Upload location: public_html/bachatgat/config.php
 * 1. Rename this file from config.sample.php to config.php
 * 2. Enter your HostKarle cPanel MySQL database credentials below
 * 3. Set a strong random SUPER_ADMIN_SETUP_KEY (used only once when setting the first Super Admin PIN)
 * 4. Keep config.php blocked via .htaccess (already configured)
 */

declare(strict_types=1);

return [
    // MySQL database credentials from HostKarle cPanel -> MySQL Databases
    'db_host' => 'localhost',
    'db_port' => 3306,
    'db_name' => 'YOUR_CPANEL_DB_NAME',
    'db_user' => 'YOUR_CPANEL_DB_USER',
    'db_pass' => 'YOUR_CPANEL_DB_PASSWORD',
    'db_charset' => 'utf8mb4',

    // Table prefix prevents any clash even if you reuse an existing database
    'table_prefix' => 'bg_',

    // One-time setup secret required ONLY to create the very first Super Admin PIN
    // Change this to a long random value before deploying!
    'super_admin_setup_key' => 'CHANGE_ME_TO_A_STRONG_SECRET_KEY',

    // Allowed Super Admin email metadata (informational)
    'super_admin_email' => 'padmakarshinde043@gmail.com',

    // Session lifetime (in seconds): 30 days
    'session_ttl_seconds' => 60 * 60 * 24 * 30,

    // Max failed login attempts per IP within window before temporary lockout
    'rate_limit_max_attempts' => 20,
    'rate_limit_window_seconds' => 300,

    // Subdomain base URL (no trailing slash)
    'base_url' => 'https://bachatgat.savezpschools.in',
];
