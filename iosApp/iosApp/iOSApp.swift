import SwiftUI
import Firebase
import FirebaseMessaging
import UserNotifications
import GoogleSignIn
import SignInKMPSwift
import AdMobKMPSwift
import ComposeApp

class AppDelegate: NSObject, UIApplicationDelegate {
    private var isFCMTokenRequestPending = false
    private var isKotlinTapBridgeReady = false
    private var hasPendingNotificationTap = false

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey : Any]? = nil
    ) -> Bool {
        FirebaseApp.configure()
        CrashlyticsInitializerKt.configureCrashlytics()
        _ = SignInCallbackHelper.shared

        UNUserNotificationCenter.current().delegate = self
        Messaging.messaging().delegate = self
        setupPushNotificationsBridge()

        UNUserNotificationCenter.current().getNotificationSettings { settings in
            switch settings.authorizationStatus {
            case .authorized, .provisional, .ephemeral:
                DispatchQueue.main.async {
                    application.registerForRemoteNotifications()
                }
            default:
                break
            }
        }

        return true
    }

    func application(
        _ app: UIApplication,
        open url: URL,
        options: [UIApplication.OpenURLOptionsKey : Any] = [:]
    ) -> Bool {
        return GIDSignIn.sharedInstance.handle(url)
    }

    func application(
        _ application: UIApplication,
        didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
    ) {
        Messaging.messaging().apnsToken = deviceToken

        if isFCMTokenRequestPending {
            isFCMTokenRequestPending = false
            fetchAndPublishFCMToken()
        }
    }

    func application(
        _ application: UIApplication,
        didFailToRegisterForRemoteNotificationsWithError error: Error
    ) {
        if isFCMTokenRequestPending {
            isFCMTokenRequestPending = false
            NotificationCenter.default.post(
                name: NSNotification.Name("FCMTokenResponse"),
                object: nil,
                userInfo: [:]
            )
        }
    }

    private func setupPushNotificationsBridge() {
        NotificationCenter.default.addObserver(
            forName: NSNotification.Name("FCMTokenRequested"),
            object: nil,
            queue: .main
        ) { [weak self] _ in
            if Messaging.messaging().apnsToken == nil {
                self?.isFCMTokenRequestPending = true
                return
            }
            self?.fetchAndPublishFCMToken()
        }

        NotificationCenter.default.addObserver(
            forName: NSNotification.Name("PushNotificationTapBridgeReady"),
            object: nil,
            queue: .main
        ) { [weak self] _ in
            guard let self = self else { return }
            self.isKotlinTapBridgeReady = true
            if self.hasPendingNotificationTap {
                self.hasPendingNotificationTap = false
                self.publishNotificationTap()
            }
        }
    }

    private func publishNotificationTap() {
        NotificationCenter.default.post(
            name: NSNotification.Name("PushNotificationTapped"),
            object: nil
        )
    }

    private func fetchAndPublishFCMToken() {
        Messaging.messaging().token { token, _ in
            NotificationCenter.default.post(
                name: NSNotification.Name("FCMTokenResponse"),
                object: nil,
                userInfo: token != nil ? ["token": token!] : [:]
            )
        }
    }
}

extension AppDelegate: MessagingDelegate {
    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        guard let fcmToken = fcmToken else { return }
        NotificationCenter.default.post(
            name: NSNotification.Name("FCMTokenRefreshed"),
            object: nil,
            userInfo: ["token": fcmToken]
        )
    }
}

extension AppDelegate: UNUserNotificationCenterDelegate {
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .list, .sound])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        let type = response.notification.request.content.userInfo["type"] as? String
        if type == "routine_invite" {
            if isKotlinTapBridgeReady {
                publishNotificationTap()
            } else {
                hasPendingNotificationTap = true
            }
        }
        completionHandler()
    }
}

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var appDelegate

    init() {
        AppModuleKt.doInitKoin(config: { _ in })
        AdMobKMPBridge.start()
        AdsInitializerKt.configureAds()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
