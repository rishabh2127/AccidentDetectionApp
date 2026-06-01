# Smart Accident Detection System

## Overview

Smart Accident Detection System is an Android application developed to automatically detect possible road accidents using smartphone sensors and location services. When a potential accident is detected, the application alerts the user and, if no response is received within a specified time, sends emergency notifications along with the user's location to registered emergency contacts.

## Features

* Automatic accident detection using device sensors
* Real-time location tracking using GPS
* Emergency alert system
* SMS notifications to emergency contacts
* Contact management for emergency responders
* Alarm and countdown mechanism to prevent false alerts
* Background monitoring service
* Firebase integration for data management

## Technologies Used

* Android Studio
* Kotlin
* Firebase
* Google Play Services Location API
* SMS Manager
* Android Sensors (Accelerometer)

## System Workflow

1. The application continuously monitors sensor data.
2. A sudden impact or abnormal movement is detected.
3. An alarm and countdown are displayed to the user.
4. If the user cancels the alert, no action is taken.
5. If there is no response, the application obtains the current GPS location.
6. Emergency contacts receive an SMS containing the accident alert and location details.

## Project Structure

* Accident Detection Module
* Location Tracking Module
* Emergency Contact Management
* SMS Notification Service
* Firebase Integration
* User Settings and Configuration

## Requirements

* Android 8.0 (API Level 26) or higher
* Internet connection (for Firebase features)
* Location permission
* SMS permission

## Future Enhancements

* Integration with hospitals and emergency services
* Machine learning-based accident detection
* Cloud-based analytics dashboard
* Voice-based emergency assistance
* Automatic emergency call functionality

## Author

Rishabh Joshi

## Academic Project

This project was developed as a major academic project for educational and learning purposes.
