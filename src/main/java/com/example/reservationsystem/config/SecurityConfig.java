package com.example.reservationsystem.config; // セキュリティ設定クラスを置くパッケージ

import org.springframework.context.annotation.Bean; // @Bean アノテーション（DIコンテナに登録）
import org.springframework.context.annotation.Configuration; // 設定クラスの印
import org.springframework.security.config.annotation.web.builders.HttpSecurity; // HTTP セキュリティ設定のビルダー
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity; // WebSecurity を有効化するアノテーション
import org.springframework.security.core.userdetails.UserDetailsService; // ユーザ情報を提供するインタフェース
import org.springframework.security.core.userdetails.UsernameNotFoundException; // ユーザ未発見時の例外
import org.springframework.security.crypto.password.NoOpPasswordEncoder; // パスワードを平文扱いする開発用エンコーダ（本番では非推奨）
import org.springframework.security.crypto.password.PasswordEncoder; // パスワードエンコードの抽象
import org.springframework.security.web.SecurityFilterChain; // セキュリティフィルタチェーン本体

import com.example.reservationsystem.repository.UserRepository; // ユーザ取得のためのリポジトリ

@Configuration // このクラスが設定クラスであることを宣言
@EnableWebSecurity // Spring Security の Web セキュリティを有効化
// ★補足: メソッドレベルの @PreAuthorize を有効化したい場合は @EnableMethodSecurity を併用推奨
public class SecurityConfig {

	@Bean // SecurityFilterChain を DI コンテナに登録
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception { // HttpSecurity で認可/認証/ログイン/ログアウト等を構築
		http
				.authorizeHttpRequests(authorize -> authorize // リクエストごとの認可ルール定義
						.requestMatchers("/login", "/css/**", "/js/**").permitAll() // ログイン画面・静的ファイルは未認証でも許可
						.requestMatchers("/admin/**").hasRole("ADMIN") // /admin 配下は ADMIN ロールのみ
						.requestMatchers("/staff/**").hasAnyRole("STAFF", "ADMIN") // /staff 配下は STAFF か ADMIN
						.anyRequest().authenticated() // それ以外は認証必須
				)
				.formLogin(form -> form // フォームログインの設定
						.loginPage("/login") // ログインページの URL（Controller 側に @GetMapping("/login") が必要）
						.defaultSuccessUrl("/dashboard", true) // 認証成功時の遷移先（常に /dashboard へ）
						.permitAll() // ログイン自体は誰でもアクセス可能
				)
				.logout(logout -> logout // ログアウトの設定
						.logoutUrl("/logout") // ログアウトのエンドポイント（POST を推奨）
						.logoutSuccessUrl("/login?logout") // ログアウト成功後はログイン画面にメッセージ付きで戻る
						.permitAll() // 誰でも叩ける
				);
		// ★注意: CSRF はデフォルト有効。全ての POST フォームに CSRF hidden を入れないと 403 になる。
		return http.build(); // 上記設定から SecurityFilterChain を構築して返す
	}

	@Bean // UserDetailsService を DI コンテナに登録（Spring Security がユーザ検索に使用）
	public UserDetailsService userDetailsService(UserRepository userRepository) { // UserRepository を利用してメールアドレスで検索
		return email -> userRepository.findByEmail(email) // ログインフォームの "username" は実質メールアドレスとして扱う
				.map(user -> org.springframework.security.core.userdetails.User.builder() // Spring Security 標準の User をビルド
						.username(user.getEmail()) // ユーザ名＝メールアドレス
						.password(user.getPassword()) // DB 上のパスワード（NoOp の場合は平文、本番はハッシュ）
						.roles(user.getRole()) // ここで付与するロール。roles() は自動で "ROLE_" 接頭辞を付けてくれる
						.build())
				.orElseThrow(() -> new UsernameNotFoundException("User not found: " + email)); // 見つからなければ例外
	}

	@Bean // パスワードエンコーダを DI コンテナに登録
	public PasswordEncoder passwordEncoder() {
		return NoOpPasswordEncoder.getInstance(); // ★開発用: 平文で照合。動作確認は早いが本番では絶対に NG。
		// 推奨: return new BCryptPasswordEncoder(); に切替し、data.sql も BCrypt ハッシュへ置換すること。
	}
}
