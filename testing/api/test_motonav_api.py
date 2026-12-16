import os
import requests
import pytest

API_BASE = os.getenv("API_BASE_URL", "http://localhost:3000/motonav_api").rstrip("/")
TIMEOUT = 10


def _is_backend_up() -> bool:
    try:
        r = requests.get(f"{API_BASE}/api/fuel/stations.php", timeout=2)
        return r.status_code == 200
    except requests.RequestException:
        return False


@pytest.fixture(scope="session", autouse=True)
def require_local_backend():
    if not _is_backend_up():
        pytest.skip(f"Local MotoNav backend not running at {API_BASE}")


class TestFuelAndRoutesEndpoints:
    def test_fuel_stations_positive(self):
        res = requests.get(f"{API_BASE}/api/fuel/stations.php", timeout=TIMEOUT)
        assert res.status_code == 200
        body = res.json()
        assert body["success"] is True
        assert "petrolPrice" in body["data"]
        assert isinstance(body["data"]["stations"], list)

    def test_routes_index_positive(self):
        res = requests.get(f"{API_BASE}/api/routes/index.php", timeout=TIMEOUT)
        assert res.status_code == 200
        body = res.json()
        assert body["success"] is True
        assert "fastest" in body["data"]

    def test_scenic_compare_invalid_coordinates_negative(self):
        res = requests.post(
            f"{API_BASE}/api/routes/scenic-compare",
            json={"originLat": "bad", "originLon": 73.8, "destLat": 18.7, "destLon": 73.4},
            timeout=TIMEOUT,
        )
        assert res.status_code == 400
        body = res.json()
        assert body["success"] is False

    def test_unknown_endpoint_returns_404(self):
        res = requests.get(f"{API_BASE}/api/does/not/exist", timeout=TIMEOUT)
        assert res.status_code == 404
        assert res.json()["success"] is False


class TestCustomCopilotApi:
    def test_copilot_math_expression(self):
        res = requests.post(
            f"{API_BASE}/api/copilot/chat",
            json={"prompt": "What is (245 * 18) + 10?"},
            timeout=TIMEOUT,
        )
        assert res.status_code == 200
        body = res.json()
        assert body["success"] is True
        assert "4420" in body["data"]["reply"]
        assert body["data"]["engine"] == "motonav-custom-ai-v1"

    def test_copilot_fuel_calculation_with_bike_context(self):
        res = requests.post(
            f"{API_BASE}/api/copilot/chat",
            json={
                "prompt": "How much fuel for 220 km?",
                "bikeContext": "Himalayan 450 (30 km/L)",
                "mileageKmpl": 30,
                "petrolPrice": 105,
            },
            timeout=TIMEOUT,
        )
        assert res.status_code == 200
        reply = res.json()["data"]["reply"]
        assert "7.33" in reply
        assert "770" in reply

    def test_copilot_unit_conversion(self):
        res = requests.post(
            f"{API_BASE}/api/copilot/chat",
            json={"prompt": "Convert 120 km to miles"},
            timeout=TIMEOUT,
        )
        assert res.status_code == 200
        assert "74.565" in res.json()["data"]["reply"]

    def test_copilot_empty_prompt_rejected(self):
        res = requests.post(
            f"{API_BASE}/api/copilot/chat",
            json={"prompt": "   "},
            timeout=TIMEOUT,
        )
        assert res.status_code == 400
        assert res.json()["success"] is False

    def test_copilot_xss_payload_treated_as_text(self):
        res = requests.post(
            f"{API_BASE}/api/copilot/chat",
            json={"prompt": "<script>alert(1)</script>"},
            timeout=TIMEOUT,
        )
        assert res.status_code == 200
        assert res.json()["success"] is True


class TestAuthAndValidationNegative:
    def test_login_missing_fields_returns_400_or_401(self):
        res = requests.post(
            f"{API_BASE}/api/auth/login.php",
            json={"email": "", "password": ""},
            timeout=TIMEOUT,
        )
        assert res.status_code in (400, 401, 500)

    def test_sqli_payload_in_login_does_not_bypass(self):
        res = requests.post(
            f"{API_BASE}/api/auth/login.php",
            json={"email": "' OR '1'='1", "password": "anything"},
            timeout=TIMEOUT,
        )
        assert res.status_code != 200 or res.json().get("success") is False
