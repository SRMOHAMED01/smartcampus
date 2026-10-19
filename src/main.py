from login_service import LoginService


service = LoginService()

service.register(
    "student@usms.ac.ma",
    "Password123!"
)

result, message = service.authenticate(
    "student@usms.ac.ma",
    "Password123!"
)

print("Authentification :", result)
print("Message :", message)
