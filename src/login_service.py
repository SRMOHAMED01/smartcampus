import hashlib
import hmac
import os

from user import User


class LoginService:
    def __init__(self):
        self.users = {}
        self.failed_attempts = {}
        self.max_attempts = 3

    @staticmethod
    def hash_password(password):
        salt = os.urandom(16)
        key = hashlib.pbkdf2_hmac(
            "sha256", password.encode("utf-8"), salt, 200000
        )
        return salt.hex() + ":" + key.hex()

    @staticmethod
    def verify_password(password, stored):
        salt_hex, expected_hex = stored.split(":")
        key = hashlib.pbkdf2_hmac(
            "sha256",
            password.encode("utf-8"),
            bytes.fromhex(salt_hex),
            200000,
        )
        return hmac.compare_digest(key, bytes.fromhex(expected_hex))

    def register(self, email, password, active=True):
        email = email.strip().lower()
        if not email.endswith("@usms.ac.ma"):
            raise ValueError("Adresse institutionnelle requise")

        self.users[email] = User(
            email=email,
            password_hash=self.hash_password(password),
            active=active,
        )

    def authenticate(self, email, password):
        email = email.strip().lower()
        error = "Email ou mot de passe incorrect"

        if self.failed_attempts.get(email, 0) >= self.max_attempts:
            return False, "Compte temporairement bloque"

        user = self.users.get(email)

        if user is None or not user.active:
            return False, error

        if not self.verify_password(password, user.password_hash):
            self.failed_attempts[email] = (
                self.failed_attempts.get(email, 0) + 1
            )
            return False, error

        self.failed_attempts[email] = 0
        return True, "Connexion reussie"
