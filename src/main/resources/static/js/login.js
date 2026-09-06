document.addEventListener('DOMContentLoaded', () => {
	applyStoredTheme();
	applyRememberedEmail();
	document.getElementById('languageSelect').addEventListener('change', changeLanguage);
	document.querySelector('.login-form').addEventListener('submit', handleLoginSubmit);
});

function applyStoredTheme() {
	document.documentElement.dataset.theme = 'light';
}

function changeLanguage(event) {
	const url = new URL(window.location.href);
	url.searchParams.set('lang', event.target.value);
	window.location.href = url.toString();
}

function applyRememberedEmail() {
	const savedEmail = localStorage.getItem('myair-email') || '';
	const remember = localStorage.getItem('myair-remember-email') === 'true';
	const emailInput = document.getElementById('email');
	const checkbox = document.getElementById('rememberEmail');
	checkbox.checked = remember;
	if (remember && savedEmail && !emailInput.value) {
		emailInput.value = savedEmail;
	}
}

function saveEmailPreference() {
	const emailInput = document.getElementById('email');
	const checkbox = document.getElementById('rememberEmail');
	if (checkbox.checked) {
		localStorage.setItem('myair-remember-email', 'true');
		localStorage.setItem('myair-email', emailInput.value || '');
	}
	else {
		localStorage.removeItem('myair-remember-email');
		localStorage.removeItem('myair-email');
	}
}

function handleLoginSubmit() {
	saveEmailPreference();
	const button = document.getElementById('loginSubmitButton');
	const label = button.querySelector('.button-label');
	button.classList.add('is-loading');
	button.disabled = true;
	label.textContent = document.body.dataset.loginLoading || label.textContent;
}
