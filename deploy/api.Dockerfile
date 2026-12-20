FROM python:3.12-slim-bookworm

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_DISABLE_PIP_VERSION_CHECK=1 \
    PIP_NO_CACHE_DIR=1

WORKDIR /app

COPY backend/requirements.lock /app/requirements.lock
RUN pip install --no-cache-dir -r /app/requirements.lock \
    && groupadd --gid 10001 banshao \
    && useradd --uid 10001 --gid banshao --no-create-home --shell /usr/sbin/nologin banshao

COPY backend/app /app/app
COPY backend/alembic /app/alembic
COPY backend/alembic.ini /app/alembic.ini
COPY deploy/api-entrypoint.sh /usr/local/bin/banshao-entrypoint
RUN chmod 755 /usr/local/bin/banshao-entrypoint

USER 10001:10001

EXPOSE 8000
ENTRYPOINT ["banshao-entrypoint"]
