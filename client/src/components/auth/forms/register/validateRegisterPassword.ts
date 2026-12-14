export type PasswordCheck = {
    id: string;
    label: string;
    passed: boolean;
}

export function getPasswordChecks(password: string, passwordRepeat: string): PasswordCheck[] {
    const tooLong = new TextEncoder().encode(password).length > 72;

    return [
        {
            id: 'length',
            label: tooLong ? 'Пароль слишком длинный' : 'Пароль от 8 символов',
            passed: password.length >= 8 && !tooLong,
        },
        {
            id: 'not-blank',
            label: 'Пароль не пустой',
            passed: password.trim().length > 0,
        },
        {
            id: 'match',
            label: 'Пароли совпадают',
            passed: passwordRepeat.length > 0 && password === passwordRepeat,
        },
    ]
}
