import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "src"))

from login_service import LoginService


class TestLoginService(unittest.TestCase):

    def setUp(self):
        self.service = LoginService()
        self.service.register(
            "student@usms.ac.ma",
            "Password123!"
        )

    def test_successful_login(self):
        success, _ = self.service.authenticate(
            "student@usms.ac.ma", "Password123!"
        )
        self.assertTrue(success)

    def test_wrong_password(self):
        success, _ = self.service.authenticate(
            "student@usms.ac.ma", "wrong"
        )
        self.assertFalse(success)

    def test_unknown_user(self):
        success, _ = self.service.authenticate(
            "unknown@usms.ac.ma", "Password123!"
        )
        self.assertFalse(success)

    def test_invalid_domain(self):
        with self.assertRaises(ValueError):
            self.service.register("test@gmail.com", "Password123!")

    def test_inactive_account(self):
        self.service.register(
            "inactive@usms.ac.ma", "Password123!", active=False
        )
        success, _ = self.service.authenticate(
            "inactive@usms.ac.ma", "Password123!"
        )
        self.assertFalse(success)

    def test_account_locked(self):
        for _ in range(3):
            self.service.authenticate(
                "student@usms.ac.ma", "wrong"
            )

        success, message = self.service.authenticate(
            "student@usms.ac.ma", "Password123!"
        )
        self.assertFalse(success)
        self.assertEqual(message, "Compte temporairement bloque")

    def test_attempts_reset_after_success(self):
        self.service.authenticate("student@usms.ac.ma", "wrong")
        self.service.authenticate("student@usms.ac.ma", "Password123!")
        self.assertEqual(
            self.service.failed_attempts["student@usms.ac.ma"], 0
        )


if __name__ == "__main__":
    unittest.main()
