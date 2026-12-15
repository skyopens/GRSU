export enum UserRole {
    Owner = 0,
    User = 1,
    Guest = 'guest', // “Guest” is an unauthenticated visitor state, it doesn’t map to backend user.type and isn’t stored in the database.
}
