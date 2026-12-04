export default class AppError extends Error {
  public code?: number
  public status?: number

  constructor(m: string, c?: number, status?: number) {
    super(m)
    if (c != undefined) this.code = c
    if (status != undefined) this.status = status
  }
}
