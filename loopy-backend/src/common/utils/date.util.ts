const MS_PER_DAY = 86_400_000;
const MS_PER_HOUR = 3_600_000;

export function parseUtcDateOnly(isoDate: string): Date {
  const datePart = isoDate.slice(0, 10);
  return new Date(`${datePart}T00:00:00.000Z`);
}

export function todayUtcDateOnly(): Date {
  const now = new Date();
  return new Date(
    Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()),
  );
}

export function calculateDaysBetween(startDate: Date, endDate: Date): number {
  const startUtc = Date.UTC(
    startDate.getUTCFullYear(),
    startDate.getUTCMonth(),
    startDate.getUTCDate(),
  );
  const endUtc = Date.UTC(
    endDate.getUTCFullYear(),
    endDate.getUTCMonth(),
    endDate.getUTCDate(),
  );
  return Math.round((endUtc - startUtc) / MS_PER_DAY);
}

export function rentalEndDeadlineUtc(endDate: Date): Date {
  return new Date(
    Date.UTC(
      endDate.getUTCFullYear(),
      endDate.getUTCMonth(),
      endDate.getUTCDate(),
      23,
      59,
      59,
      999,
    ),
  );
}

export function calculateLateHours(endDate: Date, returnedAt: Date): number {
  const deadline = rentalEndDeadlineUtc(endDate);
  const diffMs = returnedAt.getTime() - deadline.getTime();
  if (diffMs <= 0) {
    return 0;
  }
  return Math.ceil(diffMs / MS_PER_HOUR);
}
