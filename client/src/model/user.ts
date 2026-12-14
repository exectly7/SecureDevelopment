export type UserRole = "CLIENT" | "ADMIN" | "ENGINEER" | "SUPERUSER";

export const staffRoles = ["ADMIN", "ENGINEER"] as const;
export type StaffRole = typeof staffRoles[number];

export interface CurrentUser {
    id: number;
    email: string;
    emailVerified: boolean;
    roles: UserRole[];
}

export const roleLabels: Record<UserRole, string> = {
    CLIENT: "Клиент",
    ADMIN: "Администратор",
    ENGINEER: "Инженер",
    SUPERUSER: "Суперпользователь",
};
