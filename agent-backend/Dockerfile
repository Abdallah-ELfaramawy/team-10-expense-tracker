FROM python:3.12-slim
WORKDIR /srv
COPY app ./app
ENV HOST=0.0.0.0 TRUST_PROXY=1 PYTHONUNBUFFERED=1
# Hosting platforms inject PORT; app/main.py reads it (default 8000).
EXPOSE 8000
USER nobody
CMD ["python", "app/main.py"]
