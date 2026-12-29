# Run against a local demo instance with Python Playwright and Chrome installed.
import os
from playwright.sync_api import sync_playwright

origin = os.getenv('TEST_URL', 'http://127.0.0.1:5173')
routes = {
    'etudiant': 'emploi-du-temps examens notes absences salles reservations supports profil',
    'prof.ahmed': 'emploi-du-temps notes absences salles reservations supports profil',
    'admin': 'emploi-du-temps examens absences reservations-salles etudiants annonces reunions profil',
}
errors = []


def settle(page):
    page.wait_for_load_state('networkidle')
    page.evaluate('document.fonts.ready')


with sync_playwright() as playwright:
    browser = playwright.chromium.launch(channel='chrome', headless=True)
    for index, (account, paths) in enumerate(routes.items()):
        page = browser.new_page()
        page.set_default_timeout(45000)
        page.on('pageerror', lambda error: errors.append(str(error)))
        page.on('console', lambda msg: errors.append((page.url, msg.text))
                if msg.type in ('warning', 'error') else None)
        page.on('response', lambda r: errors.append((r.status, r.url)) if r.status >= 400 else None)
        if not index:
            page.goto(origin)
            settle(page)
            fonts = page.evaluate('''async () => Promise.all([...document.fonts].map(async font => {
                await font.load()
                return font.status
            }))''')
            assert len(fonts) >= 3 and set(fonts) == {'loaded'}, fonts
            assert page.request.get(origin + '/assets/nonexistent.woff2').status == 404
            print('Fonts decoded:', len(fonts), flush=True)
        page.goto(origin + '/connexion/')
        settle(page)
        page.locator('.role-picker button').nth(index).click()
        page.fill('#email', account + '@usms.ac.ma')
        page.fill('#password', 'Passw0rd!2026')
        page.locator('form button.primary').click()
        page.wait_for_url('**/campus')
        page.locator('.notification-bell button').first.click()
        settle(page)
        blocked = '/notes' if account == 'admin' else '/etudiants'
        page.goto(origin + blocked)
        settle(page)
        assert page.url == origin + '/campus', page.url
        for path in paths.split():
            page.goto(origin + '/' + path + '/')
            settle(page)
            page.locator('.notification-bell').wait_for()
            assert page.url == origin + '/' + path, page.url
            if path == 'profil':
                page.locator('.profile-security button').click()
                page.locator('dialog input[name=currentPassword]').wait_for()
                page.keyboard.press('Escape')
                page.locator('dialog').wait_for(state='hidden')
            if path == 'examens' and page.locator('.exam-item').count():
                total = page.locator('.exam-item').count()
                page.locator('.exam-tools input').fill('introuvable-zz999')
                assert page.locator('.exam-item').count() == 0
                page.get_by_text('Tout afficher', exact=True).click()
                assert page.locator('.exam-item').count() == total
            if path == 'salles':
                page.get_by_label('Semaine suivante').click()
                card = page.locator('.room-card').first
                assert card.locator('.room-period').count() == 2
                assert card.locator('.room-slots button').count() == 10
                card.locator('.room-slots button:enabled').first.click()
                page.locator('dialog').get_by_text('Non', exact=True).click()
                page.get_by_label('Début', exact=True).fill('09:00')
                page.get_by_label('Fin', exact=True).fill('10:30')
                page.locator('.room-range').first.click()
                assert '09:00 – 10:30' in page.locator('dialog').inner_text()
                page.locator('dialog').get_by_text('Non', exact=True).click()
            if path == 'reservations':
                status = page.get_by_label('Filtrer par statut')
                status.select_option('CANCELLED')
                assert not page.locator('.booking-state:not([data-state=CANCELLED])').count()
                assert not page.locator('.booking-cancel').count()
                status.select_option('')
                if page.locator('.booking-cancel').count():
                    page.locator('.booking-cancel').first.click()
                    page.locator('dialog').get_by_text('Non', exact=True).click()
                page.locator('.booking-tools .primary').click()
                page.locator('.booking-calendar').wait_for()
            if path == 'etudiants':
                menu = page.get_by_label('Rubrique', exact=True)
                options = menu.locator('option').evaluate_all('options => options.map(o => o.value)')
                for option in options:
                    menu.select_option(option)
                    settle(page)
                menu.select_option('courses')
                settle(page)
                assert page.url.endswith('/etudiants#courses')
                page.reload()
                settle(page)
                assert menu.input_value() == 'courses'
                menu.select_option('rooms')
                settle(page)
                page.go_back()
                settle(page)
                assert menu.input_value() == 'courses'
                print('Admin sections:', len(options), flush=True)
        print(account, len(paths.split()) + 1, 'pages', errors, flush=True)
        page.close()
    browser.close()
assert not errors, errors
