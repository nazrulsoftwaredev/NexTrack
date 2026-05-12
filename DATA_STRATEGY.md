# NexTrack Data Strategy Implementation Plan

## Phase 1: Database Model Foundation (sync metadata + soft delete)
- [x] Add `updatedAt`, `syncVersion`, `isDeleted` columns to all entities
- [x] Add `yearMonth` column to TransactionEntity
- [x] Write Room migration 21 → 22
- [x] Update mappers to populate new fields on insert/update
- [x] Update queries to filter `WHERE isDeleted = 0`

## Phase 2: Precomputed Analytics
- [x] Create `MonthlySummaryEntity` table
- [x] Create `DailyCashflowEntity` table  
- [x] Update AddTransactionUseCase to increment analytics on insert
- [x] Update DashboardViewModel to read from cache tables
- [x] Backfill existing data on migration

## Phase 3: Incremental Sync Engine
- [x] Create `SyncMetadataEntity` table
- [x] Replace full snapshot listeners with incremental pull
- [x] Keep realtime listener ONLY for notifications
- [x] Add screen-scoped listeners (active wallet only)
- [x] Update OfflineSyncManager to include `updatedAt` in pushes

## Phase 4: Timeline Archival + Cleanup
- [x] Add 90-day auto-archive in DataArchivalWorker
- [x] Add soft-delete cleanup (delete rows older than 90 days with isDeleted=true)
- [x] Limit notification table growth with TTL cleanup

## Phase 5: Conflict Resolution + FTS5
- [x] Add version-based conflict resolution on sync pull
- [x] Upgrade FTS4 → FTS5
- [x] Add memory cache for dashboard summary
