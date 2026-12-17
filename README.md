
# SafetyMapper

## Neighbourhood & Campus Safety Mapper

SafetyMapper is an Android mobile application developed
for the ICT602 Group Project.

## Project Overview

SafetyMapper provides a platform for students and community
members to report environmental and safety hazards around
their campus and neighbourhood.

The application integrates location-based reporting,
interactive maps, cloud storage and administrator
verification to improve community safety awareness.

## Problem Statement

Safety hazards such as damaged roads, faulty streetlights
and unsafe public facilities may remain unreported due to
the lack of an accessible reporting platform.

SafetyMapper provides a centralized digital solution for
reporting, monitoring and managing these issues.

## Project Objectives

- Provide a user-friendly safety reporting platform.
- Allow users to report hazards with GPS locations.
- Display safety reports on an interactive map.
- Store and synchronize reports using Cloud Firestore.
- Allow authorized administrators to manage reports.
- Improve campus and neighbourhood safety awareness.

## Application Features

### User Module

- User registration and login
- Email verification
- Password reset
- Personalized dashboard
- Submit safety reports
- View personal reports
- Edit and delete eligible reports
- GPS location detection
- Manual map location selection
- Interactive safety map
- Real-time report synchronization
- Secure logout

### Administrator Module

- Role-based administrator access
- Admin dashboard
- View submitted reports
- Verify safety reports
- Resolve safety reports
- Delete reports
- Monitor report statistics

## Report Categories

- Pothole / Road
- Streetlight
- Safety Hazard

## Report Status

| Status | Description |
|--------|-------------|
| New | Newly submitted report |
| Verified | Report verified by an administrator |
| Resolved | Report marked as resolved |

## Technologies Used

| Technology | Purpose |
|------------|---------|
| Android Studio | Development environment |
| Kotlin | Application programming |
| XML | User interface design |
| Firebase Authentication | User authentication |
| Cloud Firestore | Cloud database |
| Firebase Admin SDK | Administrator authorization |
| OpenStreetMap | Interactive map |
| OSMDroid | Android map integration |
| Google Play Services | Location services |
| Gradle | Build management |
| GitHub | Version control |

## System Architecture

Android Application
|
Firebase Authentication
|
Firestore Repository
|
Cloud Firestore Database

The application uses Firebase Authentication to identify
users and Cloud Firestore to store and synchronize reports.

## User Interface

The application uses a dark Liquid Glass-inspired interface
with green accents, rounded cards and modern navigation.

## Installation

1. Clone this repository.
2. Open the project using Android Studio.
3. Configure your own Firebase project.
4. Add google-services.json to the app directory.
5. Enable Email/Password Authentication.
6. Configure Cloud Firestore and its security rules.
7. Synchronize Gradle dependencies.
8. Build and run the application.

## Security and Privacy

- Firebase Authentication protects user accounts.
- Email verification is required.
- Administrator access uses Firebase custom claims.
- Firestore Security Rules control database access.
- Report ownership is managed using Firebase UID.
- Private credentials are excluded from version control.
- Users should avoid submitting personal or private locations.

## Testing

The application testing covers:

- User authentication
- Report submission
- Report editing and deletion
- GPS location selection
- Map functionality
- Firestore synchronization
- Administrator authorization
- Report verification and resolution
- Data persistence

## Project Information

Course: ICT602

Project Type: Group Project

Platform: Android

Institution: Universiti Teknologi MARA (UiTM)

## Conclusion

SafetyMapper provides a centralized mobile solution for
reporting and managing community safety hazards through
location-based services, cloud technology and secure
administrator verification.
