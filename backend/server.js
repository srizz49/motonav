const http = require('http');
const url = require('url');
const mysql = require('mysql2/promise');
const bcrypt = require('bcryptjs');
const crypto = require('crypto');
const { compareScenicRoutes } = require('./scenicScorer');
const { generateCustomCopilotReply } = require('./copilotAi');

const PORT = 3000;

// MySQL Pool Configuration for XAMPP / Local MySQL
const dbConfig = {
    host: process.env.DB_HOST || 'localhost',
    port: process.env.DB_PORT || 3306,
    user: process.env.DB_USER || 'root',
    password: process.env.DB_PASSWORD || '',
    database: process.env.DB_NAME || 'motonav_db',
    waitForConnections: true,
    connectionLimit: 10,
    queueLimit: 0
};

const pool = mysql.createPool(dbConfig);

// Helper function to query MySQL
async function queryDb(sql, params = []) {
    try {
        const [rows] = await pool.execute(sql, params);
        return rows;
    } catch (err) {
        console.error("MySQL Query Error:", err.message, "SQL:", sql);
        throw err;
    }
}

// Password verification supporting BCrypt ($2y$, $2a$, $2b$), SHA256, and plain text
function verifyPassword(inputPassword, storedHash) {
    if (!storedHash) return false;
    if (storedHash.startsWith('$2a$') || storedHash.startsWith('$2b$') || storedHash.startsWith('$2y$')) {
        try {
            if (bcrypt.compareSync(inputPassword, storedHash)) return true;
        } catch (e) {}
    }
    const sha256 = crypto.createHash('sha256').update(inputPassword).digest('hex');
    if (storedHash.toLowerCase() === sha256.toLowerCase()) return true;
    if (storedHash === inputPassword) return true;
    return false;
}

const server = http.createServer((req, res) => {
    const parsedUrl = url.parse(req.url, true);
    const pathname = parsedUrl.pathname;
    const query = parsedUrl.query;

    res.setHeader('Access-Control-Allow-Origin', '*');
    res.setHeader('Access-Control-Allow-Methods', 'GET, POST, DELETE, OPTIONS');
    res.setHeader('Access-Control-Allow-Headers', 'Content-Type');

    if (req.method === 'OPTIONS') {
        res.writeHead(204);
        res.end();
        return;
    }

    let body = '';
    req.on('data', chunk => {
        body += chunk.toString();
    });

    req.on('end', async () => {
        let jsonBody = {};
        try {
            if (body) jsonBody = JSON.parse(body);
        } catch (e) {}

        const sendResponse = (success, message, data, statusCode = 200) => {
            res.writeHead(statusCode, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({ success, message, data }));
        };

        console.log(`[${req.method}] ${pathname}`, query, jsonBody);

        try {
            // 1. Auth: Login
            if (pathname === '/motonav_api/api/auth/login.php' && req.method === 'POST') {
                const { email, password } = jsonBody;
                if (!email || !password) {
                    return sendResponse(false, "Email and password are required.", null);
                }

                const rows = await queryDb(
                    `SELECT id, name, email, password_hash, profile_image_url as profileImageUri, bio,
                            DATE_FORMAT(created_at, '%M %Y') as memberSince
                     FROM users
                     WHERE LOWER(email) = LOWER(?)`,
                    [email.trim()]
                );

                if (rows.length === 0) {
                    return sendResponse(false, "No account found with this email. Please click Sign Up to register.", null);
                }

                const user = rows[0];
                const isValid = verifyPassword(password, user.password_hash);
                if (!isValid) {
                    return sendResponse(false, "Incorrect password. Please try again.", null);
                }

                delete user.password_hash;

                const stats = await queryDb(
                    `SELECT COUNT(*) as ridesCount, COALESCE(SUM(distance_km), 0) as totalKm
                     FROM rides_history WHERE user_id = ?`,
                    [user.id]
                );

                user.totalRidesCount = Number(stats[0].ridesCount) || 0;
                user.totalDistanceKm = Number(stats[0].totalKm) || 0.0;

                return sendResponse(true, "Login successful!", user);
            }

            // 2. Auth: Register
            if (pathname === '/motonav_api/api/auth/register.php' && req.method === 'POST') {
                const { name, email, password } = jsonBody;
                if (!name || !email || !password || password.length < 4) {
                    return sendResponse(false, "Please provide a valid name, email, and password.", null);
                }

                const existing = await queryDb(
                    `SELECT id FROM users WHERE LOWER(email) = LOWER(?)`,
                    [email.trim()]
                );

                if (existing.length > 0) {
                    return sendResponse(false, "An account with this email address already exists. Please log in.", null);
                }

                const userId = "user_" + Date.now();
                const passwordHash = bcrypt.hashSync(password, 10);

                await queryDb(
                    `INSERT INTO users (id, name, email, password_hash, bio) VALUES (?, ?, ?, ?, ?)`,
                    [userId, name.trim(), email.trim().toLowerCase(), passwordHash, "MotoNav Rider"]
                );

                const newUser = {
                    id: userId,
                    name: name.trim(),
                    email: email.trim().toLowerCase(),
                    profileImageUri: null,
                    bio: "MotoNav Rider",
                    memberSince: "May 2025",
                    totalRidesCount: 0,
                    totalDistanceKm: 0.0
                };

                return sendResponse(true, "Account created successfully in MySQL database!", newUser);
            }

            // 3. Profile: Get
            if (pathname === '/motonav_api/api/profile/get.php' && req.method === 'GET') {
                const userId = query.user_id || "user_1";
                const rows = await queryDb(
                    `SELECT id, name, email, profile_image_url as profileImageUri, bio,
                            DATE_FORMAT(created_at, '%M %Y') as memberSince
                     FROM users WHERE id = ? OR email = ?`,
                    [userId, userId]
                );

                if (rows.length === 0) {
                    return sendResponse(false, "User not found", null);
                }

                const user = rows[0];
                const stats = await queryDb(
                    `SELECT COUNT(*) as ridesCount, COALESCE(SUM(distance_km), 0) as totalKm
                     FROM rides_history WHERE user_id = ?`,
                    [user.id]
                );

                user.totalRidesCount = Number(stats[0].ridesCount) || 0;
                user.totalDistanceKm = Number(stats[0].totalKm) || 0.0;

                return sendResponse(true, "Success", user);
            }

            // 4. Profile: Update
            if (pathname === '/motonav_api/api/profile/update.php' && req.method === 'POST') {
                const { id, bio, name } = jsonBody;
                const userId = id || query.user_id;

                if (bio !== undefined && name !== undefined) {
                    await queryDb(`UPDATE users SET bio = ?, name = ? WHERE id = ?`, [bio, name, userId]);
                } else if (bio !== undefined) {
                    await queryDb(`UPDATE users SET bio = ? WHERE id = ?`, [bio, userId]);
                }

                return sendResponse(true, "Profile updated", null);
            }

            // 5. Bikes: Get / Add / Delete
            if (pathname === '/motonav_api/api/bikes/index.php') {
                const userId = query.user_id || jsonBody.userId || "user_1";

                if (req.method === 'GET') {
                    const rows = await queryDb(
                        `SELECT id, make, model, year,
                                mileage_kmpl as mileageKmpl,
                                fuel_tank_capacity_litres as fuelTankCapacityLitres,
                                is_default as isDefault
                         FROM bikes WHERE user_id = ? ORDER BY created_at DESC`,
                        [userId]
                    );

                    const bikes = rows.map(r => ({
                        id: r.id,
                        make: r.make,
                        model: r.model,
                        year: r.year,
                        mileageKmpl: Number(r.mileageKmpl) || 30.0,
                        fuelTankCapacityLitres: Number(r.fuelTankCapacityLitres) || 15.0,
                        isDefault: Boolean(r.isDefault)
                    }));

                    return sendResponse(true, "Success", bikes);
                }

                if (req.method === 'POST') {
                    const bikeId = "bike_" + Date.now();
                    const isDef = jsonBody.isDefault ? 1 : 0;

                    if (isDef) {
                        await queryDb(`UPDATE bikes SET is_default = 0 WHERE user_id = ?`, [userId]);
                    }

                    await queryDb(
                        `INSERT INTO bikes (id, user_id, make, model, year, mileage_kmpl, fuel_tank_capacity_litres, is_default)
                         VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
                        [
                            bikeId,
                            userId,
                            jsonBody.make || "Custom Make",
                            jsonBody.model || "Custom Model",
                            jsonBody.year || 2024,
                            jsonBody.mileageKmpl || 30.0,
                            jsonBody.fuelTankCapacityLitres || 15.0,
                            isDef
                        ]
                    );

                    const newBike = {
                        id: bikeId,
                        make: jsonBody.make || "Custom Make",
                        model: jsonBody.model || "Custom Model",
                        year: jsonBody.year || 2024,
                        mileageKmpl: jsonBody.mileageKmpl || 30.0,
                        fuelTankCapacityLitres: jsonBody.fuelTankCapacityLitres || 15.0,
                        isDefault: Boolean(isDef)
                    };

                    return sendResponse(true, "Bike added to garage in MySQL", newBike);
                }

                if (req.method === 'DELETE') {
                    const bikeId = query.id;
                    await queryDb(`DELETE FROM bikes WHERE id = ?`, [bikeId]);
                    return sendResponse(true, "Bike deleted", null);
                }
            }

            // 6. Routes: Index
            if (pathname === '/motonav_api/api/routes/index.php' && req.method === 'GET') {
                const routeData = {
                    fastest: {
                        id: "route_fastest",
                        title: "NH-48 Express Corridor",
                        startLocationName: "Pune City",
                        destinationName: "Mahabaleshwar Peak",
                        type: "FASTEST",
                        distanceKm: 120.0,
                        durationMinutes: 145,
                        scenicScore: 5,
                        twistyScore: 4,
                        waypoints: [],
                        estimatedFuelCostInr: 410.0,
                        roadConditions: "4-lane dual carriageway highway, bypass roads",
                        description: "Optimized for minimal transit time and straight highway cruising."
                    }
                };
                return sendResponse(true, "Success", routeData);
            }

            // 6b. Shared Scenic Route AI Comparison (Single source of truth for Web & Android)
            if (pathname === '/motonav_api/api/routes/scenic-compare' && req.method === 'POST') {
                const originLat = Number(jsonBody.originLat);
                const originLon = Number(jsonBody.originLon);
                const destLat = Number(jsonBody.destLat);
                const destLon = Number(jsonBody.destLon);
                const destinationName = jsonBody.destinationName || 'Destination';

                if (!Number.isFinite(originLat) || !Number.isFinite(originLon) || !Number.isFinite(destLat) || !Number.isFinite(destLon)) {
                    return sendResponse(false, 'Valid originLat, originLon, destLat, destLon are required.', null, 400);
                }

                try {
                    const comparison = await compareScenicRoutes({
                        originLat,
                        originLon,
                        destLat,
                        destLon,
                        destinationName,
                    });
                    return sendResponse(true, 'Scenic route analysis complete', comparison);
                } catch (scenicErr) {
                    return sendResponse(false, scenicErr.message || 'Scenic route analysis failed', null, 502);
                }
            }

            // 6c. Shared Custom MotoNav AI Copilot (100% Gemini-Free, Own AI)
            if (pathname === '/motonav_api/api/copilot/chat' && req.method === 'POST') {
                const prompt = jsonBody.prompt || '';
                if (!String(prompt).trim()) {
                    return sendResponse(false, 'Prompt is required.', null, 400);
                }
                const reply = await generateCustomCopilotReply({
                    prompt: String(prompt),
                    history: Array.isArray(jsonBody.history) ? jsonBody.history : [],
                    bikeContext: jsonBody.bikeContext || '',
                    weatherContext: jsonBody.weatherContext || '',
                    locationContext: jsonBody.locationContext || '',
                    mileageKmpl: jsonBody.mileageKmpl,
                    tankLitres: jsonBody.tankLitres,
                    petrolPrice: jsonBody.petrolPrice,
                    ridesCount: jsonBody.ridesCount,
                    totalDistanceKm: jsonBody.totalDistanceKm,
                });
                return sendResponse(true, 'Success', { reply, engine: 'motonav-custom-ai-v1' });
            }

            // 7. Rides: Get & Record
            if (pathname === '/motonav_api/api/rides/index.php') {
                const userId = query.user_id || jsonBody.userId || "user_1";

                if (req.method === 'GET') {
                    const rows = await queryDb(
                        `SELECT id, title, date, distance_km as distanceKm, duration_minutes as durationMinutes,
                                avg_speed_kmh as avgSpeedKmh, fuel_cost_inr as fuelCostInr,
                                route_type as routeType, bike_model as bikeModel
                         FROM rides_history WHERE user_id = ? ORDER BY created_at DESC`,
                        [userId]
                    );

                    const rides = rows.map(r => ({
                        id: r.id,
                        title: r.title,
                        date: r.date,
                        distanceKm: Number(r.distanceKm),
                        durationMinutes: Number(r.durationMinutes),
                        avgSpeedKmh: Number(r.avgSpeedKmh),
                        fuelCostInr: Number(r.fuelCostInr),
                        routeType: r.routeType,
                        bikeModel: r.bikeModel
                    }));

                    return sendResponse(true, "Success", rides);
                }

                if (req.method === 'POST') {
                    const rideId = "ride_" + Date.now();
                    const dist = Number(jsonBody.distanceKm) || 50.0;
                    const dur = Number(jsonBody.durationMinutes) || 60;
                    const avgSpeed = dur > 0 ? (dist / (dur / 60.0)) : 50.0;

                    await queryDb(
                        `INSERT INTO rides_history (id, user_id, title, date, distance_km, duration_minutes, avg_speed_kmh, fuel_cost_inr, route_type, bike_model)
                         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
                        [
                            rideId,
                            userId,
                            jsonBody.title || "Rider Cruise",
                            "Today",
                            dist,
                            dur,
                            avgSpeed,
                            Number(jsonBody.fuelCostInr) || 200.0,
                            jsonBody.routeType || "FASTEST",
                            jsonBody.bikeModel || "Custom Motorcycle"
                        ]
                    );

                    const newRide = {
                        id: rideId,
                        title: jsonBody.title || "Rider Cruise",
                        date: "Today",
                        distanceKm: dist,
                        durationMinutes: dur,
                        avgSpeedKmh: avgSpeed,
                        fuelCostInr: Number(jsonBody.fuelCostInr) || 200.0,
                        routeType: jsonBody.routeType || "FASTEST",
                        bikeModel: jsonBody.bikeModel || "Custom Motorcycle"
                    };

                    return sendResponse(true, "Ride recorded in MySQL database", newRide);
                }
            }

            // 8. Fuel: Stations & Petrol Price
            if (pathname === '/motonav_api/api/fuel/stations.php' && req.method === 'GET') {
                const prices = await queryDb(`SELECT price_per_litre FROM fuel_prices ORDER BY updated_at DESC LIMIT 1`);
                const petrolPrice = prices.length > 0 ? Number(prices[0].price_per_litre) : 104.50;

                const stationRows = await queryDb(
                    `SELECT id, name, brand, address, distance_km as distanceKm,
                            is_open_24_hours as isOpen24Hours, has_air_water as hasAirWater
                     FROM fuel_stations`
                );

                const stations = stationRows.map(s => ({
                    id: s.id,
                    name: s.name,
                    brand: s.brand,
                    address: s.address,
                    distanceKm: Number(s.distanceKm),
                    isOpen24Hours: Boolean(s.isOpen24Hours),
                    hasAirWater: Boolean(s.hasAirWater)
                }));

                return sendResponse(true, "Success", { petrolPrice, stations });
            }

            // 9. Road Hazards: Get & Report
            if (pathname === '/motonav_api/api/hazards/index.php') {
                if (req.method === 'GET') {
                    const rows = await queryDb(`SELECT * FROM road_hazards ORDER BY created_at DESC`);
                    return sendResponse(true, "Success", rows);
                }
                if (req.method === 'POST') {
                    const hazardId = "hazard_" + Date.now();
                    const userId = jsonBody.userId || "user_1";
                    await queryDb(
                        `INSERT INTO road_hazards (id, user_id, hazard_type, description, latitude, longitude) VALUES (?, ?, ?, ?, ?, ?)`,
                        [hazardId, userId, jsonBody.hazardType || "Pothole", jsonBody.description || "Hazard reported by rider", jsonBody.latitude || 18.5204, jsonBody.longitude || 73.8567]
                    );
                    return sendResponse(true, "Road hazard reported successfully", { id: hazardId });
                }
            }

            // 10. Group Rides: Get & Create
            if (pathname === '/motonav_api/api/groups/index.php') {
                if (req.method === 'GET') {
                    const rows = await queryDb(`SELECT * FROM group_rides ORDER BY created_at DESC`);
                    return sendResponse(true, "Success", rows);
                }
                if (req.method === 'POST') {
                    const groupId = "group_" + Date.now();
                    const creatorId = jsonBody.creatorId || "user_1";
                    await queryDb(
                        `INSERT INTO group_rides (id, creator_id, title, destination, ride_date, max_riders, description) VALUES (?, ?, ?, ?, ?, ?, ?)`,
                        [groupId, creatorId, jsonBody.title || "Weekend Tour", jsonBody.destination || "Scenic Peak", jsonBody.rideDate || "Upcoming Sunday", jsonBody.maxRiders || 10, jsonBody.description || "Group ride event"]
                    );
                    return sendResponse(true, "Group ride created successfully", { id: groupId });
                }
            }

            // 11. Emergency Contacts: Get & Add
            if (pathname === '/motonav_api/api/emergency/contacts.php') {
                const userId = query.user_id || jsonBody.userId || "user_1";
                if (req.method === 'GET') {
                    const rows = await queryDb(`SELECT * FROM emergency_contacts WHERE user_id = ?`, [userId]);
                    return sendResponse(true, "Success", rows);
                }
                if (req.method === 'POST') {
                    const contactId = "contact_" + Date.now();
                    await queryDb(
                        `INSERT INTO emergency_contacts (id, user_id, contact_name, phone_number, relationship) VALUES (?, ?, ?, ?, ?)`,
                        [contactId, userId, jsonBody.contactName || "Ice Contact", jsonBody.phoneNumber || "+1234567890", jsonBody.relationship || "Family"]
                    );
                    return sendResponse(true, "Emergency contact added", { id: contactId });
                }
            }

            // 12. Bike Maintenance: Get & Add
            if (pathname === '/motonav_api/api/maintenance/index.php') {
                const bikeId = query.bike_id || jsonBody.bikeId || "bike_1";
                if (req.method === 'GET') {
                    const rows = await queryDb(`SELECT * FROM bike_maintenance WHERE bike_id = ? ORDER BY service_date DESC`, [bikeId]);
                    return sendResponse(true, "Success", rows);
                }
                if (req.method === 'POST') {
                    const serviceId = "maint_" + Date.now();
                    await queryDb(
                        `INSERT INTO bike_maintenance (id, bike_id, service_type, odometer_km, service_date, cost_inr, notes) VALUES (?, ?, ?, ?, ?, ?, ?)`,
                        [serviceId, bikeId, jsonBody.serviceType || "Oil Change", jsonBody.odometerKm || 5000, jsonBody.serviceDate || "Today", jsonBody.costInr || 1500, jsonBody.notes || "Regular maintenance"]
                    );
                    return sendResponse(true, "Maintenance record saved", { id: serviceId });
                }
            }

            res.writeHead(404, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({ success: false, message: "Endpoint not found: " + pathname, data: null }));

        } catch (err) {
            console.error("API Processing Error:", err);
            sendResponse(false, "MySQL Server Error: " + err.message, null, 500);
        }
    });
});

server.listen(PORT, '0.0.0.0', () => {
    console.log(`MotoNav MySQL Backend running on port ${PORT} (http://localhost:${PORT}/motonav_api/) connected to motonav_db!`);
});
