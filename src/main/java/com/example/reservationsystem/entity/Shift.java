package com.example.reservationsystem.entity;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//このクラスが JPA エンティティであることを示す
@Entity
//テーブル名を shift に指定
@Table(name = "shift")
//Lombok：getter/setter/toString/equals/hashCode を自動生成
@Data
//Lombok：引数なしコンストラクタを自動生成
@NoArgsConstructor
//Lombok：全フィールド引数コンストラクタを自動生成
@AllArgsConstructor
//スタッフの出勤シフトを表すエンティティ
public class Shift {
	// 主キーの指定
	@Id
	// 採番戦略：DB の IDENTITY を使用
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	// シフトID（PK）
	private Long id;

	// 多対一でスタッフ（User）に紐づく。必須（NOT NULL）
	@ManyToOne
	// 外部キー列 staff_id。NOT NULL 制約を付与
	@JoinColumn(name = "staff_id", nullable = false)
	// シフト対象のスタッフ
	private User staff;

	// シフト日を record_date 列にマッピング。NOT NULL
	@Column(name = "record_date", nullable = false)
	// シフト日
	private LocalDate date;

	// 開始時刻を start_time 列にマッピング（NULL 可）
	@Column(name = "start_time")
	// シフト開始時刻
	private LocalTime startTime;

	// 終了時刻を end_time 列にマッピング（NULL 可）
	@Column(name = "end_time")
	// シフト終了時刻
	private LocalTime endTime;
}
